# Robot test plan

Do these in order. **If a step says stop, don't go on. Tell us what you saw.** Keep one person on the Stop button whenever the robot moves.

Steps 1 and 2 work today. Steps 3, 4 and 6 need the test OpModes from Phase 4.

## 1. Field size and start pose (10 minutes, robot off)

- [ ] Measure the inside of the field, wall to wall, both ways. Put it in `FIELD_SIZE_INCHES`.
- [ ] Put the robot at its start: back flat against the far wall, front toward the audience, turret pointing forward.
- [ ] Measure its length there, with everything on it. **Stop if it's over 18 in.**
- [ ] Measure its height with the camera on. **Stop if it's over 14 in.** The HIVE leg check used 13.8.
- [ ] Measure from the robot's center to the far wall, and to the blue wall.

**Stop if** the two field measurements differ by more than 1 in, or the size isn't between 141.5 and 144.

## 2. HIVE Test with the turret camera (20 minutes)

Follow [phase-1-hive-test.md](phase-1-hive-test.md).

- [ ] Measure the lens position and tilt. Put them in `Constants.java`.
- [ ] Hold the robot still and turn the turret slowly by hand. Tag heights must change by less than 1 in.
- [ ] Turn it faster and find where the readings go bad. That speed is `HIVE_MAX_TURRET_DEGREES_PER_SECOND`.
- [ ] Turn the turret from -90° to 270° and watch the cable.
- [ ] Tip the HIVE by hand 10 times. The count must go up by exactly 10.

**Stop if** the cable pulls tight, heights change by more than 2 in as the turret turns, or any tip is missed or counted twice.

## 3. Path 1 at low speed (20 minutes)

- [ ] No balls, shooter off, 30% speed. Run it 3 times.
- [ ] Measure the smallest gap to the HIVE bar. Expect about 2 in.
- [ ] Check where it stops at the audience FLOWER: within 1 in, every time.
- [ ] Is the arm fully down at least 6 in before the FLOWER?
- [ ] Go up to 60%, then 100%.
- [ ] Only if you chose to drive under the HIVE: repeat all of it, and watch the **top** of the robot next to the leaning legs.

**Stop if** the gap is under 1 in, it touches the HIVE at any speed, or it stops more than 2 in off.

## 4. Each other path alone (40 minutes)

For Paths 2 to 6, start by hand at the right spot. Same speeds as step 3.

- [ ] Path 2: backs **straight** out of the FLOWER. Put 4 balls in the corner. How many of 4 go in, 5 tries?
- [ ] Path 3: finished turning before the side FLOWER. Doesn't scrape the blue wall as it leaves.
- [ ] Path 4: backs straight out.
- [ ] Path 5: how many of the 4 GARDEN balls go in, 5 tries?
- [ ] Path 6: ends partly in the LOADING ZONE, not touching the wall.
- [ ] Write down every path's time.

**Stop if** the robot hits a wall while turning, moves a FLOWER, or holds 5 balls (G407).

## 5. Accuracy from every shooting spot (40 minutes)

Place the robot by hand. The right CELL must be up. Shoot 20 from each spot, in groups of 4.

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
- [ ] Time a tip, from the ball that causes it to the HIVE stopping.

**Stop if** any spot is under 14 of 20. Fix that spot before running the route. If a corner is much worse than its replacement spot, set `shootFromCorners` to false.

## 6. The full route (30 minutes)

- [ ] Run it without balls at 60%, then 100%.
- [ ] Run it with balls, the partner's 4 already in the corner.
- [ ] Run it with the partner robot dropping them. When is the partner out of the corner? It must be by 11 s.
- [ ] Run it with the corner **empty**. It must skip on without waiting.
- [ ] Run it with the Limelight unplugged. It must still park.
- [ ] Run it as the other alliance.
- [ ] Write down tips, park time and the log, 5 runs each.

**Stop if** it doesn't park, moves after 30 s, shoots while the HIVE is moving, or crosses the center line.

**Ready for a match:** 5 runs in a row with 2 or more tips and PARK. If you can't get that, use the backup route.
