# Legion Lanes balance simulator

Plays every campaign level headlessly on the real `LaneGame` rules with two scripted bots and prints a table
(win rate, stars, warriors left, how close monsters got, bites, total monster HP vs squad DPS, a verdict).
Not part of the Android build; it compiles the game's `model/` and `systems/` sources on a plain JVM.

```
./gradlew -p tools/balance-sim run -q                      # table for all levels
./gradlew -p tools/balance-sim run -q --args="calibrate"   # max monster toughness per level the best bot survives
./gradlew -p tools/balance-sim run -q --args="2-3 0.2"     # play one level with the full event log
```

Paste calibrated numbers into `CALIBRATED_HP` in `model/Levels.kt`. The game also runs the table in debug builds
when the Campaign screen opens (log tag `LegionLanes`, lines starting `SIM`).
