# 0004: Prefer Resin Descent XL for automatic hive founding

**Status:** Implemented locally; gameplay and visuals not signed off  
**Recorded:** 2026-11-30, from local commits dated November 22–26

## Context and decision

Automatic hive founding prefers the Resin Descent XL blueprint and can fall
back to another compatible plan. The village path can seed a royal egg that
leads to a Royal Drone and hive founding. Seeding and population are
configurable. Keep the Citadel available for explicit selection rather than
treating a preview as proof that the hive can execute the plan.

## Trade-offs and evidence

A preferred plan makes automatic behavior more predictable, but fit,
fallback, and worker access still depend on terrain. Validate a founding
attempt from egg to hive, population limits, and actual egg delivery in
nearby and far wings. Use an outside-plan location as a negative control.

Source: dcb69f4a through 3606df44 and the [port record](../../PORTING.md).
The local source compiled; that is not evidence of founding, delivery,
or animation correctness in the current checkout.
