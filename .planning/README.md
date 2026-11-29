# Planning

This folder holds the design and plans for restructuring the Lab Slot Booking System. Read these before you change code, and update them when a decision changes.

Explainer with diagrams and screen previews: [LabSlot Architecture Guide](https://claude.ai/artifact/PwrfRtrXkUATaGuyJZ9Y2C) (private until shared).

## Files

| File | What it answers |
|---|---|
| [STATE.md](STATE.md) | Where are we right now, and what's next? |
| [ROADMAP.md](ROADMAP.md) | Which phases are there, and which tasks are in each? |
| [DECISIONS.md](DECISIONS.md) | What did we decide, and why? |
| [01-current-state.md](01-current-state.md) | How does the app work today, and what's wrong with it? |
| [02-tech-stack.md](02-tech-stack.md) | Which tools and libraries do we use? |
| [03-architecture.md](03-architecture.md) | How is the code split into layers and packages? |
| [04-domain-model.md](04-domain-model.md) | Which tables and entities are there, how does a booking change status, and what are the business rules? |
| [05-routes-and-roles.md](05-routes-and-roles.md) | Which URLs exist, and who can open each one? |
| [06-ui-plan.md](06-ui-plan.md) | Which screens are there, and what does each one show? |
| [07-security.md](07-security.md) | How are users, passwords, forms and secrets protected? |
| [08-testing.md](08-testing.md) | What do we test, and how? |

## How to use this folder

- Change [STATE.md](STATE.md) whenever a phase starts or finishes.
- Add a new entry to [DECISIONS.md](DECISIONS.md) rather than editing an old one. If a decision changes, mark the old entry "Replaced by D-xx".
- Tick tasks in [ROADMAP.md](ROADMAP.md) as they're done.
