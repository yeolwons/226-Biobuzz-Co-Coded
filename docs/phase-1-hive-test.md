# Phase 1: HIVE Test

The "HIVE Test" TeleOp shows which CELL is up and counts tips, using the Limelight on the turret. It runs no motors, so you push the robot and turn the turret by hand.

**Press Init with the turret pointing straight ahead.** That becomes 0°.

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

Stand the robot **beside your own** HIVE, and turn the turret to point at the HIVE's middle. From there it can see tags with the HIVE tipped either way.

| Alliance | Robot center |
|---|---|
| Blue | (120, 71) |
| Red | (21.5, 71) |

The robot can face any way.

1. Measure the lens: how far ahead of the turret's axis, how high, and its tilt. Put them in `robot/Constants.java`. The 4 in, 12 in and 35° there now are only the plan.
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
| 10 | Hold the robot still and turn the turret slowly | Tag heights change by less than 1 in |
| 11 | Turn the turret quickly | "TOO FAST", and no false tips |

If a tip is called before the swing ends, lower `HIVE_STILL_INCHES` or raise `HIVE_FRAMES_TO_CONFIRM`.

Write down: frames per second, frame age, the largest spread, and how long a tip takes.

## What the camera can see

From the camera math, with the turret aimed at the HIVE:

| Where the robot is | What it sees |
|---|---|
| Far side of the field | Our tags, only when the far CELL is up |
| Audience side | Our tags, only when the audience CELL is up |
| Beside the HIVE, about y = 55 to 85, aimed at its **middle** | Our tags, whichever CELL is up |
| Under the HIVE | Nothing |

So at a shooting spot, seeing our tags means the CELL we want is up.
