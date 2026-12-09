# Search and discovery

Search combines independent query, country, region, city, genre and language criteria. Home searches all local fields, with accent-insensitive names and exact frequency tokens. A known location is interpreted only when unambiguous in the local catalogue; city confirmation requires the district/city field rather than a province or a name. Spelling suggestions are optional and never modify a frequency.

RadioBrowser sends supported filters together with a page size of 25 and advances by the raw response size, deduplicating original UUIDs. A separate city field is not available. Alternatives must satisfy all supported filters and remain explicitly unconfirmed. The other providers retain their own API limits; errors or empty responses never switch to another source.

Search generations guard result, error and loading state. The versioned first-page cache preserves provider keys and confirmed/unconfirmed classification, including successful empty responses. It is scoped to provider, criteria and mode, limited to 24 entries, 60 rows, 256 KiB per entry and seven days. Older cache entries are not reused. Cached rows are marked potentially stale.

The five built-in languages include the new labels; external v1 language packs retain native fallback. OpenRadio submission/moderation, persistent station identity, physical Android testing and other plan phases remain separate. No build or test execution is authorized by this change.


## Refinement (phase 2.1)

Home publishes one search snapshot (query, filters, effective location, choices, hits and conflict). While a new snapshot is pending, old results are not rendered as current. A known exact station name takes precedence over geographic interpretation; comma-qualified city/region[/country] is an explicit location convention when it is not a known name or a radio/frequency expression. Ambiguous locations require selection, and conflicting filters block the search instead of silently reverting to text. City confirmation still requires stored city/district metadata.

Discover initially loads only when opened. Automatic first loads honor data saver on metered networks; explicit user searches/retries are allowed. IP failures preserve existing filters. Matching local catalog rows appear first and expanded, deduplicated against remote origins; confirmed cards use a theme-accent border plus accessible text. Other candidates are separate and collapsed. A lack of remote city evidence is not a verified city match.

RadioBrowser combines the original criteria and at most one equivalent accent/decimal spelling variant, each with a 25-row server page at the same offset. The offset advances by the maximum raw page size, not the union size; both pages must succeed. Within a fetched page, votes or clicks break relevance ties. This does not guarantee exhaustive remote accent-insensitive or tokenized search. iHeartRadio and FMStream run up to four distinct supported keyword requests and apply all supported filters to the union; their APIs remain limited and do not expose independent complete pagination here. Unknown provider fields are not fabricated for filtering. No new provider integration or rights are implied. Cache v5 separates prior classifications; pages above 60 rows are not cached.

Regression tests cover unknown locations, conflicts, ambiguity, exact-name precedence, decimal frequencies, query variants, deduplication and the generation guard. Tests are written but not executed; no build, CI or device validation was authorized.
