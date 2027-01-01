# Robot test plan

Do these in order. **If a step says stop, don't go on. Tell us what you saw.** Keep one person on the Stop button whenever the robot moves.

Steps 1 to 5 use OpModes in the TeleOp list, group "Test". Steps 6 and 7 are the match autos.

## 1. Field size and start pose (10 minutes, robot off)

- [ ] Measure the inside of the field, wall to wall, both ways. Put it in `FIELD_SIZE_INCHES`.
- [ ] Put the robot at its start: back flat against the far wall, front toward the audience, turret pointing forward.
- [ ] Measure its length there, with everything on it. **Stop if it's over 18 in.**
- [ ] Measure its height with the camera on. **Stop if it's over 14 in.** The HIVE leg check used 13.8.
- [ ] Measure from the robot's center to the far wall, and to the blue wall.

**Stop if** the two field measurements differ by more than 1 in, or the size isn't between 140.5 and 144 in.

## 2. HIVE Test with the turret camera (20 minutes)

Follow [phase-1-hive-test.md](phase-1-hive-test.md).

- [ ] Measure the camera's four numbers, as described [there](phase-1-hive-test.md#measure-the-limelight). Put them in `Constants.java`.
- [ ] Hold the robot still and turn the turret slowly by hand. Tag heights must change by less than 1 in.
- [ ] Turn it faster and find where the readings go bad. That speed is `HIVE_MAX_TURRET_DEGREES_PER_SECOND`.
- [ ] Turn the turret from -90° to 270° and watch the cable.
- [ ] Tip the HIVE by hand 10 times. The count must go up by exactly 10.

**Stop if** the cable pulls tight, heights change by more than 2 in as the turret turns, or any tip is missed or counted twice.

## 3. Turret aiming (15 minutes)

OpMode: **Turret Aim Test**. The wheels are never powered. Push the robot by hand.

- [ ] Robot at the start, turret straight ahead, then Init and Start. Press **A** to start aiming.
- [ ] Look along the barrel. It should point at the middle of the CELL that's up.
- [ ] Push the robot around our half of the field. It should keep pointing there.
- [ ] Drive it past the HIVE by hand. The turret must swing the long way round once, and the cable must not catch.
- [ ] If it's off by the same angle everywhere, use the dpad to fix it, and write that number in `TURRET_TRIM_DEGREES`.

**Stop if** the turret runs into a hard stop, shakes, or is off by more than 5°. If the error is different in each place, the robot's position is wrong, not the turret.

**Then TeleOp aiming** (10 minutes). Only do this after HIVE Test has given you real heights. With a wrong tilt the camera can name the wrong CELL. Run `BlueTeleOp` or `RedTeleOp` beside your own HIVE. Press **dpad up** in the corner first if the position is wrong.

- [ ] Tip the HIVE by hand. The screen must say the CELL that's up, and the turret must aim at it.
- [ ] Unplug the Limelight. The screen must say "closest CELL", and everything else must still work.
- [ ] **dpad left** switches camera aiming off and on.

**Turn it off** if the turret swings back and forth, or the screen says the wrong CELL.

## 3b. Path 1 at low speed (20 minutes)

OpMode: **Route Step Test**, path 1. **The robot drives by itself.** B stops everything. The shooter and turret stay off.

- [ ] Check the arm time you gave us, 0.5 s down and 0.5 s up, **with a low battery**. If it's ever slower than 0.6 s, put the real time in `EST_ARM_SECONDS` first, or the arm hits the FLOWER.
- [ ] The screen must say **Pinpoint READY** while it drives.
- [ ] No balls, 30% speed. Run it 3 times.
- [ ] Measure the smallest gap to the HIVE bar. Expect about 2 in.
- [ ] Check where it stops at the audience FLOWER: within 1 in, every time.
- [ ] Is the arm fully down at least 6 in before the FLOWER?
- [ ] Go up to 60%, then 100%. **Watch the arm at each speed.** It has the least time at 100%.
- [ ] Only if you chose to drive under the HIVE: repeat all of it, and watch the **top** of the robot next to the leaning legs.

**Stop if** the gap is under 1 in, it touches the HIVE at any speed, or it stops more than 2 in off.

## 4. Each other path alone (40 minutes)

OpMode: **Route Step Test**, paths 2 to 6. The Driver Station shows where to put the robot. Same speeds as step 3b.

Paths 2 and 4 start in a FLOWER with the arm **down**. Run path 1 before path 2, and path 3 before path 4, and don't move the robot in between.

- [ ] Leaving a FLOWER: the arm stays down while the robot backs out and drives off, for about 18 in on path 2 and 0.65 s on path 4. Then it lifts.
- [ ] Do any balls fall out? Does the arm drag on the floor, or push other balls along?
- [ ] On path 2, is the arm fully up before the robot reaches the corner? On path 4, is it clear of the wall?
- [ ] Path 2: backs **straight** out of the FLOWER. Put 4 balls in the corner. How many of 4 go in, 5 tries?
- [ ] Path 3: finished turning before the side FLOWER. Doesn't scrape the blue wall as it leaves.
- [ ] Path 4: backs straight out.
- [ ] Path 5: how many of the 4 GARDEN balls go in, 5 tries?
- [ ] Path 6: ends partly in the LOADING ZONE, not touching the wall.
- [ ] Write down every path's time.

**Stop if** the robot hits a wall while turning, moves a FLOWER, or holds 5 balls (G407).

## 5. Accuracy from every shooting spot (40 minutes)

OpMode: **Shooting Spot Test**. It shows where to put the robot and counts for you: X for in, B for missed. The START button turns the shooter and turret on. The turret must point straight ahead when you press Start.

The right CELL must be up. Shoot 20 from each spot, in groups of 4 (Y). If shots miss the same way every time, fix it with the dpad and write down the trim.

| Spot | CELL up | Heading | Went in, of 20 |
|---|---|---|---|
| Start | far | 270° | |
| Audience FLOWER | audience | 270° | |
| Audience corner | audience | 270° | |
| (124, 114) | far | 45° | |
| GARDEN corner | far | 90° | |
| (111.75, 25.75) | audience | 270° | |
| (115.75, 115.75) | far | 90° | |

- [ ] Time 4 balls from the first to the last.
- [ ] Time a tip. The log shows when the HIVE starts to swing and when it stops. Put the time from the last ball landing to the start of the swing in `AutoConstants`: the slowest one plus 0.2 s in `EST_SLOWEST_TIP_START_SECONDS`, a usual one in `EST_USUAL_TIP_START_SECONDS`.
- [ ] Write down the lowest RPM while feeding. A clear dip for every ball could count our balls later.

**Stop if** any spot is under 14 of 20. Fix that spot before running the route. If a corner is much worse than its replacement spot, change `true` to `false` for that auto in `AutoKind.java`.

## 6. One Tip Auto (30 minutes)

OpMode: **One Tip Auto**, in the autonomous list. See [phase-5-one-tip-auto.md](phase-5-one-tip-auto.md).

- [ ] Press Init. Nothing may move except the flower arm.
- [ ] The screen must show a large warning until you pick an alliance. Press Start without picking one: the robot must stand still.
- [ ] Turn the turret straight ahead before you press Start.
- [ ] Try every choice with the dpad. Check the alliance on the screen before each run.
- [ ] Run it with balls. It must wait at the start until the HIVE has tipped, then park.
- [ ] Load only 2 balls. It must notice the HIVE didn't tip, fetch more, and try again.
- [ ] Unplug the Limelight and run it. It must still shoot and park.
- [ ] On the FAST start, choose the **wrong** alliance without starting. The camera line must **not** say OK.
- [ ] Unplug the Pinpoint, lift the wheels off the floor, and run it. The wheels must not turn.
- [ ] Hold the robot for 2 seconds on its way. It must carry on, and park.
- [ ] Repeat the first run as the other alliance, and from the other start position.
- [ ] Open the log file. Is the slowest loop under 100 ms?

**Stop if** it doesn't park, anything moves after it ends, it shoots while the HIVE is moving, or it goes the wrong way for your alliance.

**Ready for a match:** 5 runs in a row with a tip and PARK.

## 7. Two Tip Auto, then Adaptive Auto (60 minutes)

Do all of this with **Two Tip Auto** first. Then repeat it with **Adaptive Auto (3 tips)**.

- [ ] Run it without balls at the corner, to watch the driving. Someone keeps a hand on Stop.
- [ ] Run it with balls, the partner's 4 already in the corner.
- [ ] Run it with the partner robot dropping them. When is the partner out of the corner? It must be by **9 s**.
- [ ] Run it with the corner **empty**, once with the partner set to "leaves us" and once to "nothing we can use".
- [ ] Load only 2 balls. It must notice the first tip failed, and fix it.
- [ ] Hold the robot for 5 seconds on its way. It must carry on, and park.
- [ ] Unplug the Limelight and run it. It must still park.
- [ ] Repeat the first run as the other alliance.
- [ ] Write down tips and park time, and keep the logs of 5 runs each.

**Stop if** it doesn't park, moves after 30 s, shoots while the HIVE is moving, holds 5 balls, or crosses the center line.

**Ready for a match:** 5 runs in a row with 2 or more tips and PARK. Until then, use One Tip Auto.
