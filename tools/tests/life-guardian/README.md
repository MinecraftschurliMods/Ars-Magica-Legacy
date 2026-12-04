# Life Guardian moon regression

The book requires a full moon, but the old generated ritual requires a new moon.
This native test loads the ritual from the server registry and checks its moon
requirement against each of the eight actual Overworld moon phases. It fails on
the unpatched 1.7.1 ritual and passes when the ritual requires `full_moon`.

Run `python build.py --runtime /path/to/disposable/server --javac /path/to/javac`
to build the test addon. The runtime must contain the mod and its dependencies,
plus the patched NeoForge server and libraries. Copy the resulting
`life-guardian-test.jar` into that disposable server's `mods` directory.

Start the server with `-Dars.lifeGuardian.test=true`, `server-ip=127.0.0.1`, and no
players. Run `lifeGuardianMoonTest` from its console. Success creates
`life-guardian-moon-test.txt`; failure throws an assertion naming the phase.
Remove the test addon afterward. It is not a production addon.

For the full summon reproduction, build the book's chalk circle and four lit
candles in the Overworld. During a full moon, have a player kill a baby villager
at its center. Unpatched 1.7.1 does not spawn the guardian; the corrected ritual
does. An adult villager, an incomplete circle, unlit candles, and a non-player
kill should still fail. This focused automated test checks the moon requirement,
not the entity-death event or structure validator.
