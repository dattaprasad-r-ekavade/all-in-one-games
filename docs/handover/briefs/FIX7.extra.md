## Brief: FIX7 - Every tap gives visible and tactile feedback

Owner: "the feedback for the taps is non existent, feels like i'm touching a rock when using the app, needs tactile feedback visually." Research: docs/reports/fidelity-parity-research.md section 2.2 (press feedback) and 2.9 (haptics). Read both first.

1. Add one shared press-feedback modifier in ui/components (e.g. `Modifier.pressFeedback(interactionSource)`): while pressed, scale to 0.96 with a fast spring (stiffness ~ Spring.StiffnessMedium, dampingRatio ~0.6) and darken/lighten 6-8%; on release springs back. Respect reduced motion (system animator scale 0 or app reduce-motion option if present: scale effect off, colour change stays).
2. Light haptic on press for buttons and chips: `HapticFeedbackConstants.KEYBOARD_TAP` / `VIRTUAL_KEY` via LocalView.performHapticFeedback, only when the app's haptics setting is on (AppSettings.hapticsEnabled; find how BoardHaptics reads it and reuse that path).
3. Apply it in the shared components: Buttons.kt (PrimaryButton, SecondaryButton), Chip.kt, WitgridCard.kt (when onClick != null), ToolBarItem.kt, ListRow.kt, SegmentedControl.kt, and the IconActionButton. Every game tile, Play button, chip and header icon then gets it for free.
4. Board cells are out of scope (game boards have their own input); do not change games/**.
5. No new libraries.

Owns: app/src/main/kotlin/com/datathecodie/witgrid/ui/components/**, tests under ui/components/**.
Tests: the pressed-scale value function (pressed/not pressed, reduce motion on/off).
