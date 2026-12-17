# Publishing Hue Tap Dial Controller

<!-- SPDX-License-Identifier: MIT -->

This repository is ready for uploading to GitHub. Its HPM structure follows the Dashboard Layout Studio layout and naming conventions.

## Repository destination

The manifests target the following separate repository:

- GitHub owner: `imdrewsf`
- Repository: `Hue-Tap-Dial-Controller`
- Branch: `main`
- GitHub URL: https://github.com/imdrewsf/Hue-Tap-Dial-Controller

The package is intentionally separate from DLS. The existing DLS repository stays unchanged.

## Publish the files

1. Create the GitHub repository named **Hue-Tap-Dial-Controller** under **imdrewsf**, or use the existing repository if one has already been created. The hub needs unauthenticated access to the raw files, so use a public repository.
2. Extract the release ZIP into the root of your existing local repository, preserving the `apps/`, `drivers/`, `hpm/`, `docs/` and `tools/` directories. Keep the existing `.git` directory. Remove superseded HTDC user-guide versions from `docs/` if they are no longer intended to be published. Do not upload only the ZIP as a release attachment.
3. Commit to the `main` branch. Check that README, LICENSE, both JSON files, two apps and eleven drivers are present.
4. Open the following custom repository URL in a private browser window to check that it returns JSON without authentication:

   https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json

5. Open the package manifest URL and all thirteen component URLs to verify that each returns the intended file rather than an error page. Check the direct-install manifest URL shown below. Both user guide files must also be accessible from the GitHub README.

   https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/refs/heads/main/hpm/packageManifest.json
6. Add the custom repository in HPM using the repository.json address from step 4. Install the package on a test hub first and confirm that both apps and all eleven drivers are installed, then create the controller and test actual dial behavior. Test updating and repairing a package under the same namespace before relying on automatic updates.

A GitHub release/tag is optional for HPM. HPM reads the raw files on `main`, not a release ZIP.

## Future releases

- Keep the custom repository URL, package manifest path, namespace, component names and all thirteen UUIDs stable.
- Increment the package-level numeric version in `hpm/packageManifest.json`. Update the release date and notes. All components are versioned as a package, just as the DLS launcher is.
- Update the visible version in the controller and source headers, README, CHANGELOG and accompanying docs. Update documentation filenames and README links together.
- Run `python tools/validate_hpm.py` from the repository root.
- Publish the changed code, docs and manifests together. Verify the raw URLs and test HPM Update and Repair.
- Version 0.1.9 is the initial public beta, so the manifest uses the normal numeric version and the README and release notes identify its beta status. A separate stable/beta channel can be added after a stable release exists.

No HPM central directory submission has been made. If selecting another repository name or branch, change every raw GitHub URL, repository URL, document link and installation instruction before distributing. Do not regenerate the component UUIDs.

## Optional: combine with DLS later

If you eventually want one repository link for both products, add the HTDC package entry to a shared HPM repository file, without altering the HTDC package manifest URL or component UUIDs. Do not overwrite the existing DLS package entry.

This release package is prepared for publication. The current archive has passed local validation. Publishing it and testing installation and operation on a live Hubitat hub remain separate steps.

## Copyright and licensing

Copyright (c) 2026 Andrew Peck. Licensed under the MIT License. See [LICENSE](LICENSE).
