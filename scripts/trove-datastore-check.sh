#!/bin/bash
# trove-datastore-check: invoked via `!include-raw-escape:` from data/builder-macros.yaml.
# DATASTORE and DATASTORE_VERSION are injected as env vars by the macro; CLOUD and
# AVAILABILITY_ZONE come from the build parameters. Runs the comprehensive trove
# whitelist against one datastore version; test classes for the other datastores
# skip themselves because only DATASTORE is enabled. No `set`: like
# tempest-check-whitelist.sh, RET=${PIPESTATUS[0]} and the cleanup must always run.
# shellcheck disable=SC1091  # tempest venv activate script only exists at runtime
. /opt/tempest/bin/activate
tmpdir=$(mktemp -d --suffix=_tempest)
cd "$WORKSPACE/tempest/" || exit 1
echo "==> ./setup_tempest.py -s $AVAILABILITY_ZONE -e $CLOUD -j check-trove --trove-datastore $DATASTORE --trove-datastore-version $DATASTORE_VERSION $tmpdir"
./setup_tempest.py -s "$AVAILABILITY_ZONE" -e "$CLOUD" -j check-trove \
    --trove-datastore "$DATASTORE" --trove-datastore-version "$DATASTORE_VERSION" "$tmpdir" || exit 1
cd "$tmpdir" || exit 1
stestr run --include-list "$WORKSPACE/tempest/whitelists/check-trove-comprehensive.yaml" --serial 2>&1 | grep --line-buffered -vE ' \w+Warning: |self._sock = None'
RET=${PIPESTATUS[0]}
rm -rf "$tmpdir"
exit "$RET"
