# Search and discovery

Search combines independent query, country, region, city, genre and language criteria. Home searches all local fields, with accent-insensitive names and exact frequency tokens. A known location is interpreted only when unambiguous in the local catalogue; city confirmation requires the district/city field rather than a province or a name. Spelling suggestions are optional and never modify a frequency.

RadioBrowser sends supported filters together with a page size of 25 and advances by the raw response size, deduplicating original UUIDs. A separate city field is not available. Alternatives must satisfy all supported filters and remain explicitly unconfirmed. The other providers retain their own API limits; errors or empty responses never switch to another source.

Search generations guard result, error and loading state. The versioned first-page cache preserves provider keys and confirmed/unconfirmed classification, including successful empty responses. It is scoped to provider, criteria and mode, limited to 24 entries, 60 rows, 256 KiB per entry and seven days. Older cache entries are not reused. Cached rows are marked potentially stale.

The five built-in languages include the new labels; external v1 language packs retain native fallback. OpenRadio submission/moderation, persistent station identity, physical Android testing and other plan phases remain separate. No build or test execution is authorized by this change.
