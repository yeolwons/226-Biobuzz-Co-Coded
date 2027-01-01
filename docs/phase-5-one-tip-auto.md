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
| The first 4 aren't enough | parked at about 13 s | parked at about 12 s |

So there is plenty of time to spare, even on a slow robot.

## How to run it

1. Put the robot at its start, **turret pointing straight ahead**, arm up, 4 balls in.
2. Choose **One Tip Auto** and press Init. Only the flower arm may move, and only if it isn't up already.
3. Pick your alliance: **dpad left = BLUE, right = RED**. Until you do, a large warning fills the screen. Then set the rest: up and down pick a line, left and right change it.

| Line | Choices |
|---|---|
| Alliance | BLUE, RED |
| Start | FAST: back against the wall. BACKUP: side against the wall, the old ThreeTipAuto start. |
| Partner | Leaves us 4 balls, shoots their 4, or nothing |
| Tips to go for | 1 (this auto only goes for 1) |

4. Check the screen: Limelight connected, camera **OK**, battery, **FTC Dashboard off**. On the FAST start, if the camera line says anything but **OK**, check the alliance, how the HIVE is set, and the tag heights. On the BACKUP start the camera can't see our tags during init, and that's normal.
5. Turn the turret straight ahead, then press Start.

**Every time you press Init, the alliance is empty again and the start goes back to FAST.** If nobody picks an alliance, the robot **stands still**. Then nobody checked the start position either, and from a wrong start it would drive into a wall. Standing still costs us 28 points, but breaks nothing.

## When something goes wrong

| Problem | What it does |
|---|---|
| No Limelight, or it stops working | Goes by the 4 shots, then parks |
| The camera reads wrong (bent mount, wrong tag heights) | Ignores it for the rest of the match, and says so in the log |
| The Pinpoint fails | Stands still, and says so on the screen and in the log |
| The shooter or turret doesn't work | Gives up after 2 tries and parks |
| Blocked | Tries another way, then parks |

On the laptop, in 400 matches with random trouble (misses, slow robot, short blocks, a camera that is missing, wrong or dies partway), it parked in all 400 and got the tip in 388. That is with my guessed times.

## Match log

Every auto that was started saves a file on the Control Hub, also if the code crashes, in `FIRST/data/auto-logs`, named with the date and time. It opens in a spreadsheet: time, position, step, balls held, CELL load, tips, HIVE, shots, battery, and every decision with its reason. The last line says how fast the loop ran.

It is kept in memory during the auto and written when it ends, so it doesn't slow the robot. The newest 40 files are kept.

## What changed elsewhere

- **The planner now stays to check the last tip it wants**, if it could still fix a miss. This is what makes the fallback reliable. The 2 and 3 tip results didn't change.
- **The camera has to earn our trust.** We know how the HIVE is set when the match starts, so the camera must show that first. If it says something impossible, like a tip before anyone has shot, we ignore it.
- **Shooting from a FLOWER spot:** if the robot has to drive back there only to shoot, it now stops just in front of the FLOWER instead of driving into it.

## Fixed after the review

The read-only reviewer found these, and each one now has a test:

- **A camera that was connected but read wrong made the auto park without shooting.** A tilt error of 5 or 6° was enough. That was worse than having no camera.
- A shaky picture before the first shot could count as a tip.
- If the camera died partway, the 1-tip auto drove a long route instead of parking.
- The 30 s clock started a moment late.
- No log was saved after a crash.

While testing those fixes I blocked the pretend robot at every quarter second of the route, and found a real hang: going back to a FLOWER to shoot, it waited forever for its arm.
