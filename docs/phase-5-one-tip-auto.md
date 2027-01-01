# Phase 5: One Tip Auto

**This has not run on the robot.** Don't use it in a match until it passes steps 1 to 6 of the [robot test plan](robot-test-plan.md).

It is our reliable fallback: shoot 4, make sure the HIVE tipped, LEAVE and PARK. That is 20 + 3 + 5 = **28 points**.

## What it does

1. Shoots the 4 preloads from the start. 3 are enough for the first tip, so one can miss.
2. **Stays there and watches the HIVE**, instead of driving off and hoping.
3. It tipped: drives straight to PARK.
4. It didn't tip: gets 4 more balls from the nearest source, shoots again from an easier spot, then parks.

| Estimated times | FAST start | BACKUP start |
|---|---|---|
| Everything goes right | parked at about 7 s | parked at about 7 s |
| The first 4 aren't enough | parked at about 13 s | parked at about 11 s |

So there is plenty of time to spare, even on a slow robot.

## How to run it

1. Put the robot at its start, **turret pointing straight ahead**, arm up, 4 balls in.
2. Choose **One Tip Auto** and press Init. Only the flower arm may move, and only if it isn't up already.
3. Set the choices with the dpad: up and down pick a line, left and right change it.

| Line | Choices |
|---|---|
| Alliance | BLUE, RED |
| Start | FAST: back against the wall. BACKUP: side against the wall, the old ThreeTipAuto start. |
| Partner | Leaves us 4 balls, shoots their 4, or nothing |
| Tips to go for | 1 (this auto only goes for 1) |

4. Check the screen: Limelight connected, HIVE seen, battery, **Dashboard off**.
5. Press Start.

**The choices go back to BLUE and FAST every time you press Init.** Check them before every match.

## When something goes wrong

| Problem | What it does |
|---|---|
| No Limelight | Goes by the 4 shots, then parks |
| The shooter or turret doesn't work | Gives up after 2 tries and parks |
| Blocked | Tries another way, then parks |
| The camera loses the HIVE before it swings | Goes for more balls to be safe |

On the laptop, in 400 matches with random trouble (misses, slow robot, no camera, short blocks), it parked in all 400 and got the tip in 392. That is with my guessed times.

## Match log

Every auto saves a file on the Control Hub, in `FIRST/data/auto-logs`, named with the date and time. It opens in a spreadsheet: time, position, step, balls held, CELL load, tips, HIVE, shots, battery, and every decision with its reason. The last line says how fast the loop ran.

It is kept in memory during the auto and written when it ends, so it doesn't slow the robot. The newest 40 files are kept.

## What changed elsewhere

- **The planner now stays to check the last tip it wants**, if it could still fix a miss. This is what makes the fallback reliable. The 2 and 3 tip results didn't change.
- **It counts a tip as sure when it saw the HIVE swing.** From a shooting spot the tags turn away when it tips, so we rarely see the end.

## For Phase 6

`PlannedAuto.java` does all the work. The 2 and 3 tip autos only have to allow more tips.
