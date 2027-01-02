---
name: 2027-01-02 Drop On Death
description: drop_on_death per profession, 0.5.0.
---

# Drop On Death

- Column `identity_professions.drop_on_death`, boolean on PostgreSQL and MongoDB, 0 or 1 elsewhere, default false.
- Read from the database at each death, so servers sharing it agree.
- A player who leaves before the answer still loses the profession.
