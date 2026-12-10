# Contributing

Thanks for helping. Handoff is an independent, decentralized standard: no launcher owns it. Changes are judged by whether every launcher, port and emulator can live with them.

- **Open an issue first** for any new field or behaviour change, with the real case it solves.
- **Additions only.** Existing fields keep their meaning; new fields are optional. A breaking change needs a new `format`.
- **Keep the schema, SPEC.md and the templates in step** in the same pull request, with a small example.
- **Templates stay dependency-free** and small enough to read in one sitting. Security checks in them (caller certificate, archive validation, atomic import) are never removed.
- Security problems: see [docs/security.md](docs/security.md#reporting-a-problem).
