#!/usr/bin/env bash
set -euo pipefail

IMAGE_NAME="${IMAGE_NAME:-nbank-tests}"
LOCAL_TAG="${LOCAL_TAG:-latest}"
TAG="${TAG:-latest}"
DOCKERHUB_USERNAME="khava02"

LOCAL_IMAGE="${IMAGE_NAME}:${LOCAL_TAG}"
REMOTE_IMAGE="${DOCKERHUB_USERNAME}/${IMAGE_NAME}:${TAG}"

docker image inspect "$LOCAL_IMAGE" >/dev/null

if [[ -z "${DOCKERHUB_TOKEN:-}" ]]; then
    read -r -s -p 'Вставь новый токен Docker Hub: ' DOCKERHUB_TOKEN
    printf '\n'
fi
: "${DOCKERHUB_TOKEN:?Токен Docker Hub пустой}"

printf '%s\n' "$DOCKERHUB_TOKEN" |
    docker login --username "$DOCKERHUB_USERNAME" --password-stdin

docker tag "$LOCAL_IMAGE" "$REMOTE_IMAGE"
docker push "$REMOTE_IMAGE"

printf '\nОбраз опубликован.\n'
printf 'Команда для скачивания: docker pull %s\n' "$REMOTE_IMAGE"
printf 'Репозиторий: https://hub.docker.com/r/%s/%s\n' "$DOCKERHUB_USERNAME" "$IMAGE_NAME"