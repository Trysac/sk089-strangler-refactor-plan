# Rule SK089-R01: file with more lines than the limit.
# usage: awk -v limit=1000 -f r01.awk File.java ...
function flush() {
  if (name != "" && count > limit) {
    printf "%s:1: SK089-R01 class file has %d lines (limit %d)\n", name, count, limit
    found = 1
  }
}
BEGIN { if (limit == "") limit = 1000 }
FNR == 1 { flush(); name = FILENAME; count = 0 }
{ count++ }
END { flush(); exit found }
