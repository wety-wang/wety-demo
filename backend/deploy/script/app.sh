#!/usr/bin/env bash
# Spring Boot 服务启停管理脚本（兼容 macOS 与 Linux）
# 用法: ./app.sh {start|stop|restart|status} [--follow|-f] [Spring 启动参数...]

set -u

# 兼容 macOS（无 GNU readlink -f 的旧环境）与 Linux 的脚本目录解析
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
if [ -n "${APP_HOME:-}" ]; then
    APP_HOME="$(cd -P "$APP_HOME" >/dev/null 2>&1 && pwd)"
elif [ -f "$SCRIPT_DIR/${APP_NAME:-backend-1.0.0.jar}" ]; then
    APP_HOME="$SCRIPT_DIR"
else
    # 兼容直接从 backend/deploy/script/ 目录执行且 jar 位于 backend/target/ 的场景
    APP_HOME="$SCRIPT_DIR"
fi

# 与 backend/pom.xml (artifactId=backend, version=1.0.0) 保持一致，支持环境变量覆盖
APP_NAME="${APP_NAME:-backend-1.0.0.jar}"
JVM_OPTS="${JVM_OPTS:--Dname=${APP_NAME}}"
APP_ARGS="${APP_ARGS:-}"
SERVER_PORT="${SERVER_PORT:-6676}"
START_TIMEOUT="${START_TIMEOUT:-30}"
STOP_TIMEOUT="${STOP_TIMEOUT:-30}"
LOG_PATH="${LOG_PATH:-${APP_HOME}/logs/info.log}"

help() {
    echo "-------------------------------------"
    echo "应用目录: ${APP_HOME}"
    echo "应用 JAR: ${APP_NAME}"
    echo "日志路径: ${LOG_PATH}"
    echo ""
    echo "用法: $0 <command> [options]"
    echo "  status               查看当前应用运行状态"
    echo "  start [args...]      启动应用（默认后台启动并轮询检测，不阻塞）"
    echo "                       传入 -f / --follow 可在启动后持续输出日志"
    echo "  stop                 优雅停止应用（超时 ${STOP_TIMEOUT}s 后强杀兜底）"
    echo "  restart [args...]    重启应用"
    echo ""
    echo "常用环境变量:"
    echo "  APP_NAME             JAR 文件名（默认: backend-1.0.0.jar）"
    echo "  APP_HOME             JAR 所在目录（默认: 脚本所在目录）"
    echo "  JVM_OPTS             JVM 参数（置于 -jar 之前）"
    echo "  APP_ARGS             Spring 启动参数（置于 JAR 之后）"
    echo "  SERVER_PORT          健康检查端口（默认: 6676）"
    echo "  HEALTH_CHECK_URL     自定义 Actuator 健康检查 URL"
    echo "-------------------------------------"
}

find_pids() {
    ps -ef | awk -v app="$APP_NAME" '
        /java/ && index($0, app) > 0 && !/awk/ { print $2 }
    '
}

extract_port() {
    local combined_args="$1"
    local port=""
    for token in $combined_args; do
        case "$token" in
            --server.port=*)
                port="${token#--server.port=}"
                ;;
            -Dserver.port=*)
                port="${token#-Dserver.port=}"
                ;;
        esac
    done
    if [ -n "$port" ]; then
        echo "$port"
    else
        echo "$SERVER_PORT"
    fi
}

check_health() {
    local health_url="$1"
    if ! command -v curl >/dev/null 2>&1; then
        return 2
    fi
    local body
    body="$(curl -fsS --max-time 2 "$health_url" 2>/dev/null || true)"
    if [ -z "$body" ]; then
        return 1
    fi
    case "$body" in
        *'"status":"UP"'*|*'"status": "UP"'*)
            return 0
            ;;
        *)
            return 1
            ;;
    esac
}

start() {
    local follow="false"
    local cli_args=""

    while [ $# -gt 0 ]; do
        case "$1" in
            -f|--follow)
                follow="true"
                shift
                ;;
            *)
                cli_args="${cli_args:+$cli_args }$1"
                shift
                ;;
        esac
    done

    local combined_app_args="${APP_ARGS}"
    if [ -n "$cli_args" ]; then
        combined_app_args="${combined_app_args:+$combined_app_args }$cli_args"
    fi

    local existing_pid
    existing_pid="$(find_pids)"
    if [ -n "$existing_pid" ]; then
        echo "$APP_NAME is already running (pid: $existing_pid)."
        return 0
    fi

    if [ ! -f "$APP_HOME/$APP_NAME" ]; then
        echo "ERROR: JAR file not found: $APP_HOME/$APP_NAME" >&2
        return 1
    fi

    mkdir -p "$(dirname "$LOG_PATH")"
    cd "$APP_HOME" || return 1

    # 参数顺序必须为：java $JVM_OPTS -jar "$APP_NAME" $APP_ARGS
    # shellcheck disable=SC2086
    nohup java $JVM_OPTS -jar "$APP_NAME" $combined_app_args >/dev/null 2>&1 &
    local launch_pid=$!

    local effective_port
    effective_port="$(extract_port "$JVM_OPTS $combined_app_args")"
    local health_url="${HEALTH_CHECK_URL:-http://127.0.0.1:${effective_port}/actuator/health}"

    echo "Starting $APP_NAME (pid: $launch_pid)..."

    local elapsed=0
    local healthy="false"
    while [ "$elapsed" -lt "$START_TIMEOUT" ]; do
        if ! kill -0 "$launch_pid" >/dev/null 2>&1; then
            echo "ERROR: $APP_NAME exited unexpectedly during startup." >&2
            if [ -f "$LOG_PATH" ]; then
                echo "--- Last 30 lines of $LOG_PATH ---" >&2
                tail -n 30 "$LOG_PATH" >&2
            fi
            return 1
        fi

        check_health "$health_url"
        local health_rc=$?
        if [ "$health_rc" -eq 0 ]; then
            healthy="true"
            break
        elif [ "$health_rc" -eq 2 ] && [ "$elapsed" -ge 2 ]; then
            # 系统未安装 curl 时，进程稳定存活 2 秒以上且日志文件已创建即视为启动成功
            if [ -f "$LOG_PATH" ] || [ "$elapsed" -ge 5 ]; then
                healthy="unknown"
                break
            fi
        fi

        sleep 1
        elapsed=$((elapsed + 1))
    done

    if ! kill -0 "$launch_pid" >/dev/null 2>&1; then
        echo "ERROR: $APP_NAME failed to stay alive." >&2
        return 1
    fi

    if [ "$healthy" = "true" ]; then
        echo "Start $APP_NAME success (pid: $launch_pid, health: UP)."
    elif [ "$healthy" = "unknown" ]; then
        echo "Start $APP_NAME success (pid: $launch_pid, curl not installed; skipped health endpoint probe)."
    else
        echo "WARNING: $APP_NAME is running (pid: $launch_pid), but health endpoint ($health_url) did not report UP within ${START_TIMEOUT}s." >&2
    fi

    if [ "$follow" = "true" ]; then
        echo "Following log: $LOG_PATH"
        tail -f "$LOG_PATH"
    fi
}

stop() {
    local pids
    pids="$(find_pids)"
    if [ -z "$pids" ]; then
        echo "$APP_NAME already stopped."
        return 0
    fi

    echo "Stopping $APP_NAME (pid: $pids)..."
    # shellcheck disable=SC2086
    kill -TERM $pids >/dev/null 2>&1 || true

    local elapsed=0
    while [ "$elapsed" -lt "$STOP_TIMEOUT" ]; do
        pids="$(find_pids)"
        if [ -z "$pids" ]; then
            echo "$APP_NAME exited gracefully."
            return 0
        fi
        sleep 1
        elapsed=$((elapsed + 1))
    done

    pids="$(find_pids)"
    if [ -n "$pids" ]; then
        echo "Graceful stop timed out after ${STOP_TIMEOUT}s, sending SIGKILL to pid: $pids..." >&2
        # shellcheck disable=SC2086
        kill -9 $pids >/dev/null 2>&1 || true
        sleep 1
    fi

    pids="$(find_pids)"
    if [ -z "$pids" ]; then
        echo "$APP_NAME stopped."
        return 0
    else
        echo "ERROR: Failed to stop $APP_NAME (remaining pid: $pids)." >&2
        return 1
    fi
}

restart() {
    stop
    sleep 2
    start "$@"
}

status() {
    local pids
    pids="$(find_pids)"
    if [ -n "$pids" ]; then
        echo "$APP_NAME is running (pid: $pids)."
        return 0
    else
        echo "$APP_NAME is not running."
        return 1
    fi
}

COMMAND="${1:-}"
if [ $# -gt 0 ]; then
    shift
fi

case "$COMMAND" in
    status)
        status
        ;;
    start)
        start "$@"
        ;;
    stop)
        stop
        ;;
    restart)
        restart "$@"
        ;;
    *)
        help
        ;;
esac
