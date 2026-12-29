# Natural journey CI diagnostic checkpoint

Not a release; deploymentAllowed=false. This checkpoint changes the automatic
graphical journey test only; it does not give heroes items, change native
combat, bypass hidden map checks, or inject server fixtures.

Evidence:
- 52423473493: the previously verified native-scroll D1-D4 run was green.
- 52424116126: mandatory build, encoding and core regression passed; genuine
  D1-D3 journey ran both original heroes alive, then the planner reported no
  disclosed reachable frontier after one search. The printed map did not
  distinguish active traps or temporary hazards.
- 52424279459: privacy checks passed.
- 52424279467: mandatory encoding, core/network/rescue tests and graphical
  build passed. Genuine D1-D4 travel succeeded; the D6 attempt failed when
  both real characters were downed in D4 combat. This is not a successful
  first-region run. Resurrection network smoke independently uses a controlled
  native damage fixture and is not evidence of a successful natural campaign.

Next-run test-only changes:
- Print disclosed traps and active visible blob/hazard cells distinctly, and
  numeric neighboring tile, hazard, occupancy and reachability information
  when the planner cannot continue. Never read hidden authority state.
- Prefer safe known routes; when both heroes are healthy and all safe options
  are exhausted, permit a last-resort known active-trap route only by normal
  adjacent user clicks. Preserve original trap resolution. Brief bounded wait
  when dynamic visible hazards obstruct an otherwise safe explorer.
- Use only genuinely owned and identified staff and supported scrolls, and
  retreat while healing only when a legal disclosed nearby position is safe.
- No assertion relaxation or fake D6 completion. The natural run must still
  prove both independent windows reached D6, with actual native first boss
  defeat and ash, identity and inventory preservation and fresh movement.

Known gaps: natural first boss success not yet verified, later complete random
campaign not yet verified; unknown scroll selection unfinished. No VPS access.
