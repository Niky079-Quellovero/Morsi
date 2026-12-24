# Morsi versioning

Morsi uses semantic versioning with explicit pre-release labels while the application is under development.

## Development stages

- `0.x.y-alpha.n`: active development. Features may be incomplete, interfaces may change, and releases are for testing.
- `0.8.0-beta.n` through the remaining `0.x` beta cycle: the application should be broadly usable, with the planned core experience present. Work focuses on stabilization, usability, and remaining gaps.
- `1.0.0`: first complete official release, when the agreed feature set is implemented and validated.

Reaching `0.8` does not mean the app is finished. Reaching `1.0` does.

## Current release

The current work is **Morsi 0.6.2-alpha.1**. This release focuses on usability, portion handling, and reliable packaged-food enrichment. Android and API versions must use the same release string. Android's integer `versionCode` increases with every installable build.

## Branch policy

- `main`: stable releases only.
- `develop/0.4`: current integration branch for the 0.5 work; rename it to `develop/0.5` after the current 0.5 changes are accepted.
- `feature/*`: isolated feature or maintenance work, merged through a pull request.
- `fix/*`: isolated bug fixes, merged through a pull request.

Do not delete historical branches until their unique work has been checked and either merged or deliberately archived. Keep pull requests in draft while a change is still being developed or tested.
