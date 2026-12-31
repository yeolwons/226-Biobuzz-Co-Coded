# Phase 1: HIVE Test

The "HIVE Test" TeleOp shows which CELL is up and counts tips, using the front Limelight. It uses no motors, so you push the robot by hand.

## How it decides

The AprilTags are under the CELLS and move with them. A CELL's tags are about 49 in high when it is up and about 34 in when it is down. Those heights are **estimates from the official drawing until you calibrate**.

| State | Meaning |
|---|---|
| `FAR_UP` | Heights have stopped changing. The CELL away from the audience is up. |
| `AUDIENCE_UP` | Heights have stopped changing. The CELL near the audience is up. |
| `SWINGING` | Moving. Don't shoot. |
| `UNKNOWN` | Can't see our tags. This does **not** mean "no tip". |

It looks at the last 5 frames that showed our tags. If the height changed by more than 1.5 in over them, the HIVE is swinging. Once it stops changing, the height says which CELL is up. If that CELL is new, it counts one tip. If the tags are hidden during a tip, it is counted when they come back. If two tips happen while hidden, both are missed.

## Set up the Limelight (once)

Do this on a laptop at http://limelight.local:5801. Practice only.

1. Plug the Limelight into the Control Hub's **blue USB 3.0 port**. Limelight says to use that port. If the robot can't find the camera, check this first.
2. In the robot configuration, its name must be `limelight`. With a wrong name, the OpMode stops with an error when you press Init.
3. In pipeline 0:
   - Pipeline type: Fiducial Markers (AprilTags)
   - Family: 36h11
   - Marker size: **82.55 mm** (3.25 in). A wrong size makes every height wrong.
   - Resolution: 1280x960. Limelight recommends the highest for 3D. It runs at about 20 frames per second.
   - Turn on 3D / "Full 3D" if there is a switch for it
4. Leave the Limelight's own camera position settings alone. Our code uses the camera position in `robot/Constants.java`.
5. Lower the exposure until the tags don't blur when the HIVE swings.

## Calibrate (about 15 minutes)

Stand the robot **beside your own** HIVE, facing it. From there it can see tags with the HIVE tipped either way.

| Alliance | Robot center | Heading |
|---|---|---|
| Blue | (125, 72) | 180° |
| Red | (19, 72) | 0° |

1. Measure the camera tilt and lens height on the robot. Fix them in `robot/Constants.java` if they differ from 49.8° and 9.1 in.
2. Start "HIVE Test". Press **X** for blue or **B** for red, then Start.
3. Tip the HIVE by hand so the **far** CELL is up. Hold still and press **A**.
4. Tip it so the **audience** CELL is up. Hold still and press **Y**.
5. Copy the four numbers from the log into `auto/AutoConstants.java`. If one says NaN, look at the log: "impossible readings" means the marker size or tilt is wrong. Otherwise those tags weren't visible, so move and try again.
6. The log also shows the spread while holding still. It should be well under 1.5 in. If it isn't, tell us before changing `HIVE_STILL_INCHES`.
7. Check one height with a tape measure from the floor to the middle of a tag. If it is more than 2 in off, check the marker size first, then the tilt.
8. Build again and do the checks below.

Up and down should be about 15 in apart. If they are less than 10 in apart, stop and tell us.

## Check that it works

Before you press Start, set the HIVE like the start of a match: **far CELL up for blue, audience CELL up for red**. Otherwise Tips starts at 1, because the code counts the first change even if it didn't see it. You can press **dpad up** at any time to set Tips back to 0.

| # | Do this | Expect |
|---|---|---|
| 1 | Hold still for 10 s | State doesn't change, rejected stays near 0 |
| 2 | Tip the HIVE at normal speed | `SWINGING`, then the other side, Tips +1 |
| 3 | Push it partway and let it fall back | `SWINGING`, then the same side, Tips unchanged |
| 4 | Tip it 10 times by hand | Tips goes up by exactly 10 |
| 5 | Cover the lens | `UNKNOWN` within half a second, Tips unchanged |
| 6 | Cover the lens, tip once, uncover | Tips +1 |
| 7 | Unplug the Limelight | "NOT CONNECTED", `UNKNOWN`, no crash |
| 8 | Shoot balls in until it tips | Same as 2. Watch whether the tip is called before the swing ends. |
| 9 | Repeat 2 and 4 as the other alliance | Same |

If a tip is called before the swing ends, lower `HIVE_STILL_INCHES` or raise `HIVE_FRAMES_TO_CONFIRM`.

Write down: frames per second, frame age, the largest spread, and how long a tip takes.

## What the fixed front camera means for our paths

The camera stays at the front, so **the robot has to face the HIVE to see it**. Today's shooting headings face away. This is the plan for Phase 3. No paths were changed in Phase 1.

### Shooting spots

These headings show all 4 tags of the raised CELL, from the same spots we shoot from now, with the tilt at 49.8°. The turret then only has to point about straight ahead.

| Spot | Heading today | Headings that see 4 tags | Turret at the middle one |
|---|---|---|---|
| Start (101, 135) | 0° | 228 to 273° | -1° |
| Shot 2 (108.5, 23) | 270° | 101 to 150° | 1° |
| Shot 3 (94, 15) | 270° | 80 to 126° | 1° |
| Shots 4, 5 (108.5, 121.5) | 270° | **211 to 259°** | -1° |

- **Shots 4 and 5 are easy:** they only need to turn 11° or more past today's heading.
- **Shot 3 can't face the HIVE**, because the robot must face the wall to use the flower.
- **Shot 2** needs about 120° more turning, then turning back for the flower. That may cost more time than it is worth.
- **The start** needs a different start pose, which you haven't approved.

### Seeing a tip happen

From a shooting spot the tags turn away when the HIVE tips, so the camera goes to `UNKNOWN`. To see the new position the robot must be beside the HIVE, about x = 112 to 135 and y = 60 to 84, facing it within about 14° (heading 166 to 194° for blue). Closer than x = 112, the robot's front gets within 5 in of the HIVE base.

**None of today's paths do this.** The easiest place to add it is along the blue wall between (135, 77) and (135, 67), if the robot faces 180° there instead of 270°. Path 7 only touches the edge of the area at its very start.

Arriving at the next shooting spot on the other side also confirms the tip, because then the new raised CELL faces us.

These numbers come from the CAD camera position and the official drawing. They assume the HIVE frame doesn't block the view. Check 2 headings from the table with "HIVE Test" before we build paths on them.
