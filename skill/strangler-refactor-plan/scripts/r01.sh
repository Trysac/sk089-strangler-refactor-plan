#!/bin/sh
# usage: r01.sh [-l limit] file.java...
# Prints file:line: SK089-R01 message. Exit 0 no findings, 1 findings, 2 usage error.
limit=1000
if [ "$#" -ge 2 ] && [ "$1" = "-l" ]; then
  limit=$2
  shift 2
fi
case "$limit" in
  '' | *[!0-9]*)
    echo "r01.sh: limit must be a number" >&2
    exit 2
    ;;
esac
if [ "$#" -eq 0 ]; then
  echo "usage: r01.sh [-l limit] file.java..." >&2
  exit 2
fi
case "$0" in
  */*) dir=${0%/*} ;;
  *) dir=. ;;
esac
exec awk -v limit="$limit" -f "$dir/r01.awk" "$@"
