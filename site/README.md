# Supergram website

The static site lives under [the project URL](https://maxim47dv.github.io/Supergram/) once published. Russian is the default. English uses `/Supergram/en/`. Both languages have a homepage, a guide, release history and a website privacy policy. The bilingual error page uses absolute project paths. No application sources, archives, SDK files or APKs go into the Pages artifact.

## Release and publishing controls

1. Review the branch and its **Supergram website** run. Check browser captures and Lighthouse reports in **website-audit**. The build runs on GitHub-hosted Ubuntu. The branch does not deploy. The **github-pages** archive contains only public site files.
2. Wait for explicit owner approval before merging or publishing. The existing Android workflow still runs on every push to main, including a merge. It skips publishing an existing v0.20. No changes to that workflow are needed.
3. After approval, set Settings → Pages → Source to GitHub Actions. Restrict the github-pages environment to trusted refs. Set the repository variable `SUPERGRAM_PAGES` to `enabled` and run the website workflow from main. Do not authorize deployment from pull requests. Check the HTTPS URL and all eight canonical pages, sitemap and a missing path before announcing the site.
4. Direct releases, completed successful main APK builds, site changes, manual runs and a weekly refresh rebuild from GitHub Releases. The completion trigger covers releases made by the repository token. Release events read site code from main. No files or scripts are consumed from the APK workflow. The deploy job has no checkout and only requests Pages and OIDC permissions. To pause future deployment clear the opt-in variable. To roll back a website issue revert the relevant website change through review. No release deletion is needed.

[GitHub Pages workflow documentation](https://docs.github.com/en/pages/getting-started-with-github-pages/using-custom-workflows-with-github-pages)

## Integrity and scope

The generator checks the latest public stable release against the paginated list, expects a numeric tag and a single matching ARM64 filename under the fixed repository. It validates GitHub's SHA-256 metadata, pins v0.20 separately, checks the release URL by HEAD without downloading the APK and stops on inconsistent inputs. Release notes are not injected as HTML. New tags get a GitHub link and date automatically. Update translated summaries, signing status, ABI and Android requirements if the release format changes. Counts cover APK assets of published non-prereleases, including repeat downloads. There is no visitor tracking or claim of unique installs.

A browser compares the selected file against the release size and SHA-256 in memory. Web Crypto needs a secure context. On an unsupported browser use the displayed checksum. Matching a digest is not a code review or an independent signature check. A shared debug key and mutable releases are important risks. Move to a protected production signing process and publish independently verifiable signing details before broad distribution. Never send a signing key through a pull request.

There are no site accounts, sessions, database, write endpoints or server-side form handlers. CSRF protection for authenticated writes is inapplicable. Theme storage is local. The site has no runtime package dependencies, third-party scripts or remote fonts. Build output is allow-listed. CI checks known secret patterns, URL schemes, internal anchors and API metadata. It tests language switching, themes, mobile navigation, digest results and rendering. npm audit covers test tools only. Dependabot tracks Actions and test packages. The site workflow pins Actions by commit. The separate legacy APK workflow uses existing version tags.

CSP and no-referrer are set in HTML. GitHub Pages controls response headers. A meta policy cannot enforce [frame-ancestors](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Headers/Content-Security-Policy/frame-ancestors). No claims about custom HSTS, X-Frame-Options or other unavailable header settings. Host logs and other projects sharing this origin are outside the site's control. No sensitive data should be stored in this origin. Protect main, require review for workflow changes and enable private reporting in repository settings.

## Google and discovery

- After publication, add the exact [URL-prefix property](https://support.google.com/webmasters/answer/34592) `https://maxim47dv.github.io/Supergram/` in [Search Console](https://search.google.com/search-console/). Use [HTML tag verification](https://support.google.com/webmasters/answer/9008080). Enter just its public content value as the Actions repository variable `GOOGLE_SITE_VERIFICATION`. Rerun the main site workflow. Confirm the value is present in the published HTML, verify, then retain it. Never paste passwords or access tokens.
- Submit [sitemap.xml](https://maxim47dv.github.io/Supergram/sitemap.xml). Use URL Inspection to test the live RU and EN homepages, check screenshots and canonical URLs, then request indexing. Test one guide and one release history page per language. Check Page indexing and sitemap status weekly. Review clicks, impressions, mobile performance and actual release counts separately every 28 days. Keep owner email notifications enabled. Investigate blocked resources, errors and duplicate canonicals. Indexing and field Core Web Vitals require real Google data.
- The included project robots.txt is a template. Google reads [only the root of the host](https://developers.google.com/crawling/docs/robots-txt/create-robots-txt). Inspect https://maxim47dv.github.io/robots.txt before launch. If the owner manages a root site, add the Sitemap directive there without replacing other rules. No other repository was changed.
- SoftwareApplication states a zero price and lists actual platform and APK details. No invented aggregateRating or review. [Google software app rich result eligibility](https://developers.google.com/search/docs/appearance/structured-data/software-app) requires a genuine review or rating. No rich result is promised.

## Proposed repository About fields

**Description** — Independent open source Telegram client for Android ARM64 with iOS-inspired UI, per-chat bookmarks, Python plugins and offline translation. Preview builds.

**Homepage** — https://maxim47dv.github.io/Supergram/

**Topics** — `android`, `telegram`, `telegram-client`, `android-app`, `arm64`, `java`, `python-plugins`, `offline-translation`, `bookmarks`, `supergram`.
