#!/usr/bin/env bash
# 脚手架项目一键初始化脚本
# 支持自定义应用名、artifactId、数据库名、后端端口、生成独立 SM2 密钥对与 --dry-run 预览

set -euo pipefail

resolve_script_dir() {
    local source_path="$1"
    local dir=""
    while [ -L "$source_path" ]; do
        dir="$(cd -P "$(dirname "$source_path")" >/dev/null 2>&1 && pwd)"
        source_path="$(readlink "$source_path")"
        case "$source_path" in
            /*) ;;
            *) source_path="$dir/$source_path" ;;
        esac
    done
    cd -P "$(dirname "$source_path")" >/dev/null 2>&1 && pwd
}

SCRIPT_DIR="$(resolve_script_dir "$0")"
REPO_ROOT="$(cd -P "$SCRIPT_DIR/.." >/dev/null 2>&1 && pwd)"

APP_NAME=""
DESCRIPTION=""
ARTIFACT_ID=""
DB_NAME=""
PORT=""
GEN_SM2="false"
DRY_RUN="false"

usage() {
    cat <<'EOF'
脚手架一键初始化脚本

用法:
  ./scripts/init-scaffold.sh [选项]

选项:
  --app-name <name>       应用显示名称（更新 pom.xml <name>、frontend/.env 标题）
  --description <text>    应用描述（更新 pom.xml <description>）
  --artifact-id <id>      Maven artifactId（更新 pom.xml、app.sh 默认 JAR 名与 backend/Dockerfile）
  --db-name <name>        MySQL 数据库名（更新 application-{dev,test}.yaml、init-db.sql、Compose 与示例环境文件）
  --port <port>           后端服务端口（更新 application.yaml、app.sh、Dockerfile、nginx.conf、前端开发代理与 Compose）
  --gen-sm2               调用本地 JDK 21 + SM2Utils.generateKeyPair() 生成全新 SM2 密钥对（仅输出环境变量配置指引，不写入仓库）
  --dry-run               仅预览将修改的文件及内容摘要，不写入磁盘
  -h, --help              显示本帮助信息

示例:
  # 预览替换效果并生成 SM2 密钥对
  ./scripts/init-scaffold.sh --app-name "Acme Admin" --artifact-id acme-api --db-name acme_admin --port 8090 --gen-sm2 --dry-run

  # 实际执行初始化
  ./scripts/init-scaffold.sh --app-name "Acme Admin" --artifact-id acme-api --db-name acme_admin --port 8090 --gen-sm2
EOF
}

log_info() {
    printf '[INFO] %s\n' "$1"
}

log_warn() {
    printf '[WARN] %s\n' "$1" >&2
}

log_error() {
    printf '[ERROR] %s\n' "$1" >&2
}

while [ $# -gt 0 ]; do
    case "$1" in
        --app-name)
            [ $# -lt 2 ] && { log_error "--app-name 缺少参数"; exit 1; }
            APP_NAME="$2"
            shift 2
            ;;
        --description)
            [ $# -lt 2 ] && { log_error "--description 缺少参数"; exit 1; }
            DESCRIPTION="$2"
            shift 2
            ;;
        --artifact-id)
            [ $# -lt 2 ] && { log_error "--artifact-id 缺少参数"; exit 1; }
            ARTIFACT_ID="$2"
            shift 2
            ;;
        --db-name)
            [ $# -lt 2 ] && { log_error "--db-name 缺少参数"; exit 1; }
            DB_NAME="$2"
            shift 2
            ;;
        --port)
            [ $# -lt 2 ] && { log_error "--port 缺少参数"; exit 1; }
            PORT="$2"
            shift 2
            ;;
        --gen-sm2)
            GEN_SM2="true"
            shift
            ;;
        --dry-run)
            DRY_RUN="true"
            shift
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            log_error "未知参数: $1"
            usage
            exit 1
            ;;
    esac
done

if [ -z "$APP_NAME" ] && [ -z "$DESCRIPTION" ] && [ -z "$ARTIFACT_ID" ] && [ -z "$DB_NAME" ] && [ -z "$PORT" ] && [ "$GEN_SM2" = "false" ]; then
    usage
    exit 0
fi

if [ -n "$ARTIFACT_ID" ] && ! printf '%s' "$ARTIFACT_ID" | grep -Eq '^[a-zA-Z0-9._-]+$'; then
    log_error "--artifact-id 仅允许字母、数字、点、下划线和连字符: $ARTIFACT_ID"
    exit 1
fi

if [ -n "$DB_NAME" ] && ! printf '%s' "$DB_NAME" | grep -Eq '^[a-zA-Z0-9_]+$'; then
    log_error "--db-name 仅允许字母、数字和下划线: $DB_NAME"
    exit 1
fi

if [ -n "$PORT" ]; then
    if ! printf '%s' "$PORT" | grep -Eq '^[0-9]+$' || [ "$PORT" -lt 1 ] || [ "$PORT" -gt 65535 ]; then
        log_error "--port 必须是 1~65535 之间的整数: $PORT"
        exit 1
    fi
fi

# 通用安全写回（自动兼容 --dry-run）
apply_file_content() {
    local target="$1"
    local tmp_file="$2"
    local summary="$3"

    if cmp -s "$target" "$tmp_file"; then
        rm -f "$tmp_file"
        log_info "无变化（跳过）: ${target#"$REPO_ROOT"/}"
        return 0
    fi

    if [ "$DRY_RUN" = "true" ]; then
        rm -f "$tmp_file"
        printf '[DRY-RUN] 将更新 %s -> %s\n' "${target#"$REPO_ROOT"/}" "$summary"
    else
        mv "$tmp_file" "$target"
        log_info "已更新 ${target#"$REPO_ROOT"/} -> $summary"
    fi
}

update_pom_xml() {
    local pom_file="$REPO_ROOT/backend/pom.xml"
    [ -f "$pom_file" ] || { log_warn "未找到 $pom_file，跳过"; return 0; }

    local tmp_file
    tmp_file="$(mktemp)"
    local summary_parts=()

    awk -v artifact="$ARTIFACT_ID" -v app_name="$APP_NAME" -v desc="$DESCRIPTION" '
        BEGIN { in_project = 0 }
        /<\/parent>/ { in_project = 1; print; next }
        /<modules>|<properties>/ { in_project = 0; print; next }
        {
            if (in_project == 1) {
                if (artifact != "" && $0 ~ /^[[:space:]]*<artifactId>.*<\/artifactId>[[:space:]]*$/) {
                    sub(/<artifactId>.*<\/artifactId>/, "<artifactId>" artifact "</artifactId>")
                } else if (app_name != "" && $0 ~ /^[[:space:]]*<name>.*<\/name>[[:space:]]*$/) {
                    sub(/<name>.*<\/name>/, "<name>" app_name "</name>")
                } else if (desc != "" && $0 ~ /^[[:space:]]*<description>.*<\/description>[[:space:]]*$/) {
                    sub(/<description>.*<\/description>/, "<description>" desc "</description>")
                }
            }
            print
        }
    ' "$pom_file" > "$tmp_file"

    [ -n "$ARTIFACT_ID" ] && summary_parts+=("artifactId=${ARTIFACT_ID}")
    [ -n "$APP_NAME" ] && summary_parts+=("name=${APP_NAME}")
    [ -n "$DESCRIPTION" ] && summary_parts+=("description=${DESCRIPTION}")
    apply_file_content "$pom_file" "$tmp_file" "${summary_parts[*]}"

    if [ -n "$ARTIFACT_ID" ]; then
        local child_pom
        for child_pom in "$REPO_ROOT"/backend/demo-*/pom.xml; do
            [ -f "$child_pom" ] || continue
            local child_tmp
            child_tmp="$(mktemp)"
            awk -v artifact="$ARTIFACT_ID" '
                BEGIN { in_parent = 0 }
                /<parent>/ { in_parent = 1; print; next }
                /<\/parent>/ { in_parent = 0; print; next }
                {
                    if (in_parent == 1 && $0 ~ /^[[:space:]]*<artifactId>.*<\/artifactId>[[:space:]]*$/) {
                        sub(/<artifactId>.*<\/artifactId>/, "<artifactId>" artifact "</artifactId>")
                    }
                    print
                }
            ' "$child_pom" > "$child_tmp"
            apply_file_content "$child_pom" "$child_tmp" "parent.artifactId=${ARTIFACT_ID}"
        done
    fi
}

read_pom_version() {
    local pom_file="$REPO_ROOT/backend/pom.xml"
    if [ ! -f "$pom_file" ]; then
        echo "1.0.0"
        return 0
    fi
    awk '
        BEGIN { in_project = 0 }
        /<\/parent>/ { in_project = 1; next }
        /<modules>|<properties>/ { in_project = 0; next }
        in_project == 1 && /<version>.*<\/version>/ {
            gsub(/.*<version>|<\/version>.*/, "")
            print
            exit
        }
    ' "$pom_file"
}

update_app_sh() {
    local app_sh="$REPO_ROOT/backend/deploy/script/app.sh"
    [ -f "$app_sh" ] || { log_warn "未找到 $app_sh，跳过"; return 0; }

    local version
    version="$(read_pom_version)"
    [ -z "$version" ] && version="1.0.0"

    local tmp_file
    tmp_file="$(mktemp)"
    local summary_parts=()

    awk -v artifact="$ARTIFACT_ID" -v version="$version" -v port="$PORT" '
        {
            if (artifact != "") {
                if ($0 ~ /\$\{APP_NAME:-[^}]+\}/) {
                    gsub(/\$\{APP_NAME:-[^}]+\}/, "${APP_NAME:-" artifact "-" version ".jar}")
                }
                if ($0 ~ /^APP_NAME="\$\{APP_NAME:-[^}]+\}"/) {
                    $0 = "APP_NAME=\"${APP_NAME:-" artifact "-" version ".jar}\""
                }
            }
            if (port != "" && $0 ~ /^SERVER_PORT="\$\{SERVER_PORT:-[0-9]+\}"/) {
                $0 = "SERVER_PORT=\"${SERVER_PORT:-" port "}\""
            }
            print
        }
    ' "$app_sh" > "$tmp_file"

    [ -n "$ARTIFACT_ID" ] && summary_parts+=("APP_NAME=${ARTIFACT_ID}-${version}.jar")
    [ -n "$PORT" ] && summary_parts+=("SERVER_PORT=${PORT}")
    apply_file_content "$app_sh" "$tmp_file" "${summary_parts[*]}"
    if [ "$DRY_RUN" != "true" ]; then
        chmod +x "$app_sh"
    fi
}

update_backend_dockerfile() {
    local dockerfile="$REPO_ROOT/backend/Dockerfile"
    [ -f "$dockerfile" ] || return 0

    local tmp_file
    tmp_file="$(mktemp)"
    local summary_parts=()

    awk -v artifact="$ARTIFACT_ID" -v port="$PORT" '
        {
            if (artifact != "" && $0 ~ /^ARG ARTIFACT_ID=/) {
                $0 = "ARG ARTIFACT_ID=" artifact
            }
            if (port != "") {
                if ($0 ~ /^ARG SERVER_PORT=/) {
                    $0 = "ARG SERVER_PORT=" port
                } else if ($0 ~ /127\.0\.0\.1:[0-9]+\/actuator\/health/) {
                    gsub(/127\.0\.0\.1:[0-9]+\/actuator\/health/, "127.0.0.1:" port "/actuator/health")
                }
            }
            print
        }
    ' "$dockerfile" > "$tmp_file"

    [ -n "$ARTIFACT_ID" ] && summary_parts+=("ARTIFACT_ID=${ARTIFACT_ID}")
    [ -n "$PORT" ] && summary_parts+=("SERVER_PORT=${PORT}")
    apply_file_content "$dockerfile" "$tmp_file" "${summary_parts[*]}"
}

update_backend_configs() {
    if [ -n "$PORT" ]; then
        local app_yaml="$REPO_ROOT/backend/demo-admin/src/main/resources/application.yaml"
        if [ -f "$app_yaml" ]; then
            local tmp_file
            tmp_file="$(mktemp)"
            awk -v port="$PORT" '
                BEGIN { in_server = 0 }
                /^server:[[:space:]]*$/ { in_server = 1; print; next }
                /^[^[:space:]#]/ { in_server = 0 }
                {
                    if (in_server == 1 && $0 ~ /^[[:space:]]+port:[[:space:]]*[0-9]+/) {
                        sub(/port:[[:space:]]*[0-9]+/, "port: " port)
                    }
                    print
                }
            ' "$app_yaml" > "$tmp_file"
            apply_file_content "$app_yaml" "$tmp_file" "server.port=${PORT}"
        fi
    fi

    if [ -n "$DB_NAME" ]; then
        local profile_file
        for profile_file in \
            "$REPO_ROOT/backend/demo-admin/src/main/resources/application-dev.yaml" \
            "$REPO_ROOT/backend/demo-admin/src/main/resources/application-test.yaml"; do
            [ -f "$profile_file" ] || continue
            local tmp_file
            tmp_file="$(mktemp)"
            # 使用兼容 BSD/macOS awk 与 GNU awk 的 match/substr 精确替换库名
            awk -v db="$DB_NAME" '
                {
                    if (match($0, /jdbc:mysql:\/\/[^\/]+\/[^?]+\?/)) {
                        prefix = substr($0, 1, RSTART - 1)
                        matched = substr($0, RSTART, RLENGTH)
                        suffix = substr($0, RSTART + RLENGTH)
                        sub(/\/[^\/?]+\?$/, "/" db "?", matched)
                        $0 = prefix matched suffix
                    }
                    print
                }
            ' "$profile_file" > "$tmp_file"
            apply_file_content "$profile_file" "$tmp_file" "datasource db=${DB_NAME}"
        done
    fi
}

update_sql_scripts() {
    [ -n "$DB_NAME" ] || return 0
    local sql_file="$REPO_ROOT/backend/deploy/sql/init-db.sql"
    [ -f "$sql_file" ] || { log_warn "未找到 $sql_file，跳过"; return 0; }

    local tmp_file
    tmp_file="$(mktemp)"
    awk -v db="$DB_NAME" '
        {
            if ($0 ~ /^USE `[^`]+`;[[:space:]]*$/) {
                $0 = "USE `" db "`;"
            }
            print
        }
    ' "$sql_file" > "$tmp_file"
    apply_file_content "$sql_file" "$tmp_file" "USE \`${DB_NAME}\`"
}

update_frontend_env() {
    if [ -n "$APP_NAME" ]; then
        local env_file="$REPO_ROOT/frontend/.env"
        if [ -f "$env_file" ]; then
            local slug_title
            slug_title="$(printf '%s' "$APP_NAME" | tr '[:upper:]' '[:lower:]' | tr ' ' '-')"
            local tmp_file
            tmp_file="$(mktemp)"
            awk -v app_name="$APP_NAME" -v title="$slug_title" '
                {
                    if ($0 ~ /^VITE_APP_NAME=/) {
                        $0 = "VITE_APP_NAME=" app_name
                    } else if ($0 ~ /^VITE_GLOB_APP_TITLE=/) {
                        $0 = "VITE_GLOB_APP_TITLE=\"" title "\""
                    }
                    print
                }
            ' "$env_file" > "$tmp_file"
            apply_file_content "$env_file" "$tmp_file" "VITE_APP_NAME=${APP_NAME}, VITE_GLOB_APP_TITLE=${slug_title}"
        fi
    fi

    if [ -n "$PORT" ]; then
        local env_dev="$REPO_ROOT/frontend/.env.development"
        if [ -f "$env_dev" ]; then
            local tmp_file
            tmp_file="$(mktemp)"
            awk -v port="$PORT" '
                {
                    if ($0 ~ /^VITE_APP_BASE_URL_DEV=/) {
                        sub(/:[0-9]+[[:space:]]*$/, ":" port)
                    }
                    print
                }
            ' "$env_dev" > "$tmp_file"
            apply_file_content "$env_dev" "$tmp_file" "VITE_APP_BASE_URL_DEV port=${PORT}"
        fi
    fi
}

update_nginx_and_compose() {
    if [ -n "$PORT" ]; then
        local nginx_conf="$REPO_ROOT/frontend/deploy/nginx.conf"
        if [ -f "$nginx_conf" ]; then
            local tmp_file
            tmp_file="$(mktemp)"
            awk -v port="$PORT" '
                {
                    if ($0 ~ /proxy_pass http:\/\/backend:[0-9]+\/;/) {
                        sub(/backend:[0-9]+\//, "backend:" port "/")
                    }
                    print
                }
            ' "$nginx_conf" > "$tmp_file"
            apply_file_content "$nginx_conf" "$tmp_file" "proxy_pass backend:${PORT}"
        fi
    fi

    local env_docker="$REPO_ROOT/.env.docker.example"
    if [ -f "$env_docker" ] && { [ -n "$DB_NAME" ] || [ -n "$PORT" ]; }; then
        local tmp_file
        tmp_file="$(mktemp)"
        local summary_parts=()
        awk -v db="$DB_NAME" -v port="$PORT" '
            {
                if (db != "" && $0 ~ /^MYSQL_DATABASE=/) {
                    $0 = "MYSQL_DATABASE=" db
                }
                if (port != "" && $0 ~ /^BACKEND_PORT=/) {
                    $0 = "BACKEND_PORT=" port
                }
                print
            }
        ' "$env_docker" > "$tmp_file"
        [ -n "$DB_NAME" ] && summary_parts+=("MYSQL_DATABASE=${DB_NAME}")
        [ -n "$PORT" ] && summary_parts+=("BACKEND_PORT=${PORT}")
        apply_file_content "$env_docker" "$tmp_file" "${summary_parts[*]}"
    fi

    local compose_file="$REPO_ROOT/docker-compose.yml"
    if [ -f "$compose_file" ] && { [ -n "$DB_NAME" ] || [ -n "$PORT" ]; }; then
        local tmp_file
        tmp_file="$(mktemp)"
        local summary_parts=()
        awk -v db="$DB_NAME" -v port="$PORT" '
            {
                if (db != "") {
                    gsub(/\$\{MYSQL_DATABASE:-[^}]+\}/, "${MYSQL_DATABASE:-" db "}")
                }
                if (port != "") {
                    gsub(/\$\{BACKEND_PORT:-[0-9]+\}:[0-9]+/, "${BACKEND_PORT:-" port "}:" port)
                }
                print
            }
        ' "$compose_file" > "$tmp_file"
        [ -n "$DB_NAME" ] && summary_parts+=("MYSQL_DATABASE=${DB_NAME}")
        [ -n "$PORT" ] && summary_parts+=("BACKEND_PORT=${PORT}")
        apply_file_content "$compose_file" "$tmp_file" "${summary_parts[*]}"
    fi
}

find_jdk21_java() {
    local candidate=""
    if command -v java >/dev/null 2>&1; then
        local ver
        ver="$(java -version 2>&1 | awk -F'"' '/version/ {print $2}' | awk -F. '{print $1}')"
        if [ -n "$ver" ] && [ "$ver" -ge 21 ] 2>/dev/null; then
            command -v java
            return 0
        fi
    fi

    if [ -x /usr/libexec/java_home ]; then
        local home21
        home21="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
        if [ -n "$home21" ] && [ -x "$home21/bin/java" ]; then
            echo "$home21/bin/java"
            return 0
        fi
    fi

    if [ -n "$candidate" ]; then
        echo "$candidate"
        return 0
    fi
    return 1
}

generate_sm2_keypair() {
    if [ "$DRY_RUN" = "true" ]; then
        printf '[DRY-RUN] 将尝试使用本地 JDK 21 调用 SM2Utils.generateKeyPair() 生成新密钥对（仅打印环境变量指引，不写入仓库）\n'
        return 0
    fi

    local java_bin=""
    java_bin="$(find_jdk21_java || true)"
    if [ -z "$java_bin" ]; then
        log_warn "未检测到 JDK 21+ 运行环境，无法直接调用 SM2Utils.generateKeyPair()。"
        cat <<'EOF'
请安装 JDK 21 并执行以下命令编译并生成独立 SM2 密钥对：
  mvn -f backend/pom.xml test-compile
  # 或在已配置 JDK 21 后重新运行:
  ./scripts/init-scaffold.sh --gen-sm2
EOF
        return 0
    fi

    local javac_bin
    javac_bin="$(dirname "$java_bin")/javac"
    if [ ! -x "$javac_bin" ]; then
        log_warn "未找到与 JDK 21 配套的 javac，无法编译临时密钥生成类。"
        return 0
    fi

    if ! command -v mvn >/dev/null 2>&1; then
        log_warn "未检测到 mvn 命令，请先安装 Maven 3.9+ 后执行 ./scripts/init-scaffold.sh --gen-sm2"
        return 0
    fi

    local work_dir
    work_dir="$(mktemp -d)"
    local cp_file="$work_dir/classpath.txt"

    log_info "正在准备后端类路径以调用 SM2Utils.generateKeyPair()..."
    if ! JAVA_HOME="$(dirname "$(dirname "$java_bin")")" mvn -q -f "$REPO_ROOT/backend/pom.xml" -pl demo-common compile dependency:build-classpath -Dmdep.outputFile="$cp_file"; then
        rm -rf "$work_dir"
        log_warn "Maven 编译或依赖解析失败，请先手动执行 mvn -f backend/pom.xml compile 后重试 --gen-sm2。"
        return 0
    fi

    local full_cp="$REPO_ROOT/backend/demo-common/target/classes:$(cat "$cp_file")"
    cat > "$work_dir/GenSm2.java" <<'JAVA_EOF'
import com.wety.demo.common.util.SM2Utils;

public class GenSm2 {
    public static void main(String[] args) {
        SM2Utils.Sm2KeyPair pair = SM2Utils.generateKeyPair();
        System.out.println("SM2_PUBLIC_KEY=" + pair.publicKey());
        System.out.println("SM2_PRIVATE_KEY=" + pair.privateKey());
    }
}
JAVA_EOF

    if ! "$javac_bin" -cp "$full_cp" -d "$work_dir" "$work_dir/GenSm2.java"; then
        rm -rf "$work_dir"
        log_warn "编译临时 GenSm2 工具失败，请检查 JDK 21 与后端编译状态。"
        return 0
    fi

    local output
    output="$("$java_bin" -cp "$work_dir:$full_cp" GenSm2)"
    rm -rf "$work_dir"

    echo ""
    echo "================ 新生成的 SM2 密钥对（请勿提交到 Git） ================"
    printf '%s\n' "$output"
    echo ""
    echo "Shell 环境变量导出示例:"
    printf '%s\n' "$output" | sed 's/^/export /'
    echo ""
    echo "请将上述键值对填入本地 .env（由 .env.docker.example 复制）或生产部署环境变量中。"
    echo "========================================================================"
}

if [ -n "$ARTIFACT_ID" ] || [ -n "$APP_NAME" ] || [ -n "$DESCRIPTION" ]; then
    update_pom_xml
fi

if [ -n "$ARTIFACT_ID" ] || [ -n "$PORT" ]; then
    update_app_sh
    update_backend_dockerfile
fi

if [ -n "$PORT" ] || [ -n "$DB_NAME" ]; then
    update_backend_configs
    update_nginx_and_compose
fi

if [ -n "$DB_NAME" ]; then
    update_sql_scripts
fi

if [ -n "$APP_NAME" ] || [ -n "$PORT" ]; then
    update_frontend_env
fi

if [ "$GEN_SM2" = "true" ]; then
    generate_sm2_keypair
fi

if [ "$DRY_RUN" = "true" ]; then
    log_info "Dry-run 预览完成，未对磁盘文件做出任何修改。"
else
    log_info "脚手架初始化执行完成。"
fi
