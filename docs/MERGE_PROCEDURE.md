# Stage 1 Merge and Patch Procedure

This procedure incorporates the Stage 1 assembly and future-patch rules supplied with the project requirements. It applies only to Support-and-resistance-5.

## Repository guardrails

- Do not modify the legacy MarketIntelligence repository.
- Do not commit out/, .venv/, generated logs, real NSE source files or local Android build output.
- Do not merge a Stage 1 patch while a required CI workflow is failing.
- Do not begin Stage 2 until every Stage 1 acceptance criterion in docs/STAGE1.md has evidence and explicit approval.
- Keep original NSE source files unchanged. Do not fabricate, reconstruct, substitute or mix dates.

## Expected Stage 1 layout

The current repository contains the original Stage 1 tree plus separately added Android CI, Python CI, Android importer tests and this merge procedure. Use the live repository tree as the source of truth; do not delete those additional files to force the older 29-file listing.

## Local setup and verification

~~~bash
git clone https://github.com/naveenm2020it-glitch/Support-and-resistance-5.git
cd Support-and-resistance-5
python -m venv .venv
source .venv/bin/activate          # Windows: .venv\Scripts\activate
pip install -r requirements.txt
pytest -q
~~~

The Python tests are offline/mocked. They verify program logic, not live NSE availability.

## Standard patch flow

~~~bash
git checkout main
git pull --ff-only
git checkout -b stage1/patch-<short-name>
# make the smallest required change
git add -A
git commit -m "stage1(patch): <what and why>"
git push origin stage1/patch-<short-name>
~~~

Open a pull request into main. Review the changed-file list, ensure unrelated files are untouched, and merge only after required checks pass. Then rerun the relevant workflow and confirm it remains green.

## Append-only discipline

1. **Add a source:** add one new SourceSpec in downloader/config.py; update tests and documentation for the new source contract.
2. **Fix URL drift:** edit only the affected source's url_templates unless a test proves another change is necessary.
3. **Change a header check:** edit only that source's required_header_tokens and add/adjust a focused test.
4. **Add a test:** prefer a new tests/test_<area>.py; do not rewrite unrelated tests.
5. **Add documentation:** prefer a new file under docs/; avoid replacing existing evidence or history.
6. **Change Stage 1 collection CI:** edit .github/workflows/nse-stage1.yml only. Android CI changes belong in .github/workflows/android-build.yml; Python-only CI changes belong in .github/workflows/python-tests.yml.
7. Do not change the orchestrator unless the defect is demonstrably in orchestration logic.

## Before merging

- [ ] pytest -q passes.
- [ ] Android unit tests/build pass when Android code or build configuration changes.
- [ ] The Stage 1 downloader workflow passes when downloader, source configuration or collection workflow changes.
- [ ] Every source in a successful package has the same trade date.
- [ ] Manifest and validation summary match the actual archive.
- [ ] No real NSE files, generated artifacts, secrets or local build outputs are committed.
- [ ] The old MarketIntelligence repository is untouched.
- [ ] Stage 2/3 files and scope are not changed by a Stage 1 patch.
