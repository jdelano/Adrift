#!/bin/bash
# The raft's in-game test: a fresh flat-ocean world on a dedicated server, and a client whose test driver
# (mod/src/main/java/dev/adrift/client/RaftTestDriver.java) joins onto the raft's core, builds on it, sails with a
# furnace smelting, steers from the helm, and breaks blocks. Needs JAVA_HOME set to a JDK 25 and xvfb-run.
#
# The flat world's seed is random, or ADRIFT_TEST_SEED (it places the lighthouse modes' islands' features).
# With ADRIFT_TEST_WORLD=normal, the world is Minecraft's default one (random seed, or ADRIFT_TEST_SEED), where the
# spawn is usually on land, in place of the flat ocean: the raft must find the sea, and the player must board it.
# With --pack, the pack's own mods (tools/pack_mods.py) load alongside the companion mod; without, they're cleared.
#
# Logs go to mod/build/raft-test/ (grep the client's for "[adrift-test]"), screenshots to mod/run/screenshots/adrift_*.
# Errors from OpenAL/ALSA and the X11 cursor are expected in a headless run.
set -u
: "${JAVA_HOME:?set JAVA_HOME to a JDK 25}"
cd "$(dirname "$0")/../mod"
MOD=$(pwd)
LOGS=$MOD/build/raft-test
mkdir -p "$LOGS" run run-server

# The dev server is the Java process running in run-server (its command line needn't name its main class).
servers() {
    for p in $(pgrep java); do
        [ "$(readlink /proc/$p/cwd 2>/dev/null)" = "$MOD/run-server" ] && echo "$p"
    done
}

stop_server() {
    for p in $(servers); do kill "$p"; done
    # Wait until it has saved and gone (up to a minute), so the next run can delete its world.
    for _ in $(seq 1 60); do
        alive=0
        [ -n "$(servers)" ] && alive=1
        [ "$alive" = 0 ] && break
        sleep 1
    done
}

# A flat ocean, 20 deep, on a server that doesn't allow flying; the dev client's player ("Dev") is an operator.
echo "eula=true" > run-server/eula.txt
cat > run-server/server.properties <<'PROPS'
online-mode=false
allow-flight=false
spawn-protection=0
level-name=world
spawn-monsters=false
difficulty=peaceful
view-distance=12
PROPS
if [ "${ADRIFT_TEST_WORLD:-flat}" = normal ]; then
    printf 'level-type=minecraft\\:normal\ngenerate-structures=true\nlevel-seed=%s\n' "${ADRIFT_TEST_SEED:-}" >> run-server/server.properties
else
    cat >> run-server/server.properties <<'PROPS'
level-type=minecraft\:flat
generator-settings={"layers"\:[{"block"\:"minecraft\:bedrock","height"\:1},{"block"\:"minecraft\:sand","height"\:3},{"block"\:"minecraft\:water","height"\:20}],"biome"\:"minecraft\:ocean"}
generate-structures=false
PROPS
    [ -n "${ADRIFT_TEST_SEED:-}" ] && printf 'level-seed=%s\n' "$ADRIFT_TEST_SEED" >> run-server/server.properties
fi
echo '[{"uuid":"380df991-f603-344c-a090-369bad2a924a","name":"Dev","level":4,"bypassesPlayerLimit":false}]' > run-server/ops.json
[ -f run/options.txt ] || printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\npauseOnLostFocus:false\ntutorialStep:none\nguiScale:2\nrenderDistance:12\n' > run/options.txt

if [ "${1:-}" = "--pack" ]; then
    python3 -I ../tools/pack_mods.py || exit 1
else
    python3 -I ../tools/pack_mods.py --clear
fi

stop_server
rm -rf run-server/world
ADRIFT_MAKE_WORLD=1 timeout 600 ./gradlew runServer -q > "$LOGS/server-world.log" 2>&1
# No natural weather from Storms in the test's world (the world's server configs override the instance's), so no passing
# storm pushes the raft through the steps that time its drift; Storms' commands still make storms, as the storm steps do.
mkdir -p run-server/world/serverconfig
echo 'dimensionFrequencies = ["minecraft:overworld 0"]' > run-server/world/serverconfig/storms-server.toml
./gradlew runServer -q > "$LOGS/server.log" 2>&1 &
for _ in $(seq 1 60); do grep -q "Done (" "$LOGS/server.log" && break; sleep 3; done
rm -f run/screenshots/adrift_*.png
# Twenty minutes: the whole run, the ending and its epilogue twice included, takes over ten on a slow machine.
ADRIFT_TEST=1 timeout 1200 xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClient -q -PquickPlayServer=localhost > "$LOGS/client.log" 2>&1
echo "client exited with $?"
stop_server

grep -h "Launched the first raft\|Found no open sea" "$LOGS/server-world.log" "$LOGS/server.log" | sed 's/.*\]: //'
grep "\[adrift-test\]" "$LOGS/client.log" | sed 's/.*\[adrift-test\] //'
grep "\[CHAT\].*block data" "$LOGS/client.log" | sed 's/.*\[CHAT\] /the furnace in the hold after the voyage: /'
grep "\[CHAT\].*\(health \|natural_health\)" "$LOGS/client.log" | sed "s/.*\[CHAT\] /chat: /"
echo "Adrift models that failed to bake: $(grep -c "Unable to bake.*adrift" "$LOGS/client.log")"
echo "server warnings (moved wrongly, kicked): $(grep -ci 'moved wrongly\|kicked' "$LOGS/server.log")"
