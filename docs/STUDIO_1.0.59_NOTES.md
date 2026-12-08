# 1.0.59 notes

## What broke in 1.0.58
On Android 13+ (the lens tier), the frost underlay is a bare View inside wrap-content containers (the dock frame, sheet panels). A bare View measured with AT_MOST reports the full spec size, so the dock frame grew to screen height and its white glass face covered the page; dock buttons floated mid-screen. Lower tiers never hit it because their ImageView child has no intrinsic size.

## The fix
- The lens/image child of a FrostView reports 0 in the measure pass, so wrap-content hosts size themselves by their real content.
- A new Glass.frostHost FrameLayout stretches FrostView children to the host's final bounds at layout time; the dock frame and sheet panels are frost hosts.
- Frost capture (dock tick, sheet capture) is wrapped: any failure on a phone drops that frost surface and restores the plain flat dock/sheet instead of breaking the screen.
- Frost.snapshot keeps the backdrop if the page content cannot draw into a software canvas (hardware-only shader content).

## Tests
- New FrostLayoutTest (4): dock wraps and hugs the bottom, page not covered, sheet wraps its content, frost surfaces ask for no space in a wrap pass. These fail on the 1.0.58 code and pass now.
- FrostTest (10) unchanged, green.
