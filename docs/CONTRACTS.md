# API contracts: Profile section

The single source of truth for the client, covering the whole Profile section: **Phase 1**
(public profile and statistics), **Phase 2** (lists), **Phase 3** (social: follows, blocks,
reports, activities), **Phase 4** (reactions, comments, notifications) and **Phase 5** (account
deletion and export).

## Common conventions

- Base path `/api`. Everything requires Sanctum authentication: a bearer token (native client) or
  a session + XSRF (web). Without authentication: `401`.
- API Platform resources speak JSON:API: `Accept`/`Content-Type: application/vnd.api+json`.
  Endpoints marked **plain JSON** answer `application/json`.
- Token abilities: `profile` for `users`, follows, blocks, reports, reactions, comments and
  notifications and the account; `library` for
  `library_entries`, lists, statistics and activities. A
  token without the required ability gets `403`.
- Collections: `page=N` (from 1), a fixed 30 items, `page[size]` ignored, `meta.totalItems` always
  present.
- Timestamps carry time and offset (`2026-01-01T00:00:00+01:00`); plain dates (`start_date`,
  `end_date`) stay `YYYY-MM-DD`.
- IGDB ids (games, platforms) are positive integers, not checked against IGDB.
- Attributes whose value is `null` are omitted from responses (existing behaviour): treat a missing
  attribute as `null`. An attribute hidden by visibility rules is missing the same way.

### Errors

A JSON:API document `{"errors": [{...}]}`. Every error has `status` (a string) and `code`.

| `code` | Status | Meaning |
|---|---|---|
| `profile_private` | 403 | The profile is private and the caller is not its owner |
| `user_blocked` | 403 | The caller and the profile's owner are in a block, whoever blocked whom |
| `cannot_follow_self` | 422 | Following yourself |
| `cannot_block_self` | 422 | Blocking yourself |
| `invalid_import_batch` | 422 | A malformed `X-Library-Import` header (see Activities) |
| `review_required` | 422 | Liking or commenting a library entry without a review (`review`, `rating_details` and `rating` all empty) |
| *HTTP status* (`"401"`, `"403"`, `"404"`…) | same as the code | Generic errors: the `code` is the status, as today |
| `<id>/data.attributes.<field>` | 422 | Attribute validation (unchanged): one error per field, the field is the suffix after `/` |

The client must tell cases apart by `code`, never by `title` or `detail`, which are free text.
Specific codes are also sent in the `X-Error-Code` header.

---

## User

Resource type `User`, UUID id.

### Endpoints

| Method and path | Access |
|---|---|
| `GET /users` | Without `filter[search]`: holds only the current user (unchanged) |
| `GET /users?filter[search]=<text>` | Searches every user, private ones included (with the reduced profile) |
| `GET /users/{id}` | Any user outside a block (otherwise `403 user_blocked`); the visible fields depend on ownership and visibility |
| `GET /users/{id}/followers` | Who follows that user. Visible profile required: `403 profile_private` / `user_blocked` |
| `GET /users/{id}/following` | Whom that user follows, same rules |
| `PATCH /users/{id}` | Owner only; `404` for anyone else |

### Attributes

| Attribute | Type | Writable | Visible to | Constraints |
|---|---|---|---|---|
| `nickname` | string? | yes | everyone | 3–30 characters among letters (accented ones too), digits, `_`, `.`, `-`; unique regardless of case |
| `name` | string | yes | everyone | `first_name` + `last_name` |
| `picture` | string? | yes | everyone | URL http(s) o null; Gravatar calcolato dal server quando il provider non fornisce un URL |
| `visibility` | `public` \| `private` | yes | everyone | default `public` |
| `first_name`, `last_name` | string? | yes | visible profile | max 255 |
| `bio` | string? | yes | visible profile | max 500 |
| `banner_game_id` | int? | yes | visible profile | positive integer; null together with `banner_image_id`, or set together |
| `banner_image_id` | string? | yes | visible profile | IGDB `image_id`, max 255 |
| `platforms_ids` | int[] | yes | visible profile | IGDB platforms the user **owns**; positive integers, no duplicates. Not to be confused with `LibraryEntry.platforms_ids`, the platforms of that entry |
| `created_at`, `updated_at` | datetime | no | visible profile | |
| `followers_count`, `following_count` | int | no | visible profile | |
| `is_followed_by_me` | bool | no | visible profile | the caller follows this user |
| `follows_me` | bool | no | visible profile | this user follows the caller |
| `email` | string | no | owner only | |
| `email_verified_at` | datetime? | no | owner only | |
| `picture_edit_url` | string? | no | owner only | null when the server has none configured |

"Visible profile" means the caller is the owner, or the profile is `public` and neither user
blocked the other. On a private profile
everyone else gets only `id`, `nickname`, `name`, `picture` and `visibility`. The same rules apply
when `User` is included as a relationship (e.g. `library_entries?include=user`).

A `nickname` identical to the current one is always accepted, even if it predates these rules, so a
PATCH that sends back the whole profile does not fail on a legacy nickname with spaces.

### Filters

- `filter[search]`: max 100 characters. Every word (space separated) must appear in `nickname`,
  `first_name` or `last_name`, regardless of case. `%` and `_` are literal. It covers private
  profiles too: their `name` (first + last name) is part of the public card anyway, so the search
  reveals nothing more. Users in a block with the caller are left out.

`/users/{id}/followers` and `/users/{id}/following` leave out users in a block with the caller.

### Errors

`404` unknown user, or PATCH on another user · `403` token without `profile` · `422` validation.

### Example

```http
PATCH /api/users/0199…
Content-Type: application/vnd.api+json

{"data": {"type": "User", "id": "0199…", "attributes": {
  "bio": "I play everything", "banner_game_id": 1942, "banner_image_id": "sc6xyz",
  "visibility": "private"}}}
```

```json
{"data": {"id": "0199…", "type": "User", "attributes": {
  "nickname": "maicol", "name": "Maicol B", "visibility": "private",
  "bio": "I play everything", "banner_game_id": 1942, "banner_image_id": "sc6xyz",
  "platforms_ids": [],
  "email": "me@example.com", "email_verified_at": "2026-01-01T00:00:00+01:00",
  "picture_edit_url": "https://account.example.com/profile",
  "created_at": "2026-01-01T00:00:00+01:00", "updated_at": "2026-10-17T15:00:00+02:00"}}}
```

The same user seen by someone else:

```json
{"data": {"id": "0199…", "type": "User", "attributes": {
  "nickname": "maicol", "name": "Maicol B", "visibility": "private"}}}
```

---

## LibraryEntry (changes)

Existing endpoints, attributes, filters and sorts are unchanged. Additions:

### Attributes

| Attribute | Type | Writable | Notes |
|---|---|---|---|
| `review_spoiler` | bool | yes | default `false` |
| `review_updated_at` | datetime? | no (ignored if sent) | changes only when the `review` text changes; `null` ↔ `""` is not an edit |
| `likes_count` | int | no | likes of the review |
| `liked_by_me` | bool | no | the caller liked it |
| `comments_count` | int | no | comments on the review, replies excluded, minus those by users in a block with the caller |
| `rating_details` | object? | yes | `{"<key>": {"rating": int, "review": string}}`. Keys: `gameplay`, `story`, `cast`, `technical`, `audio`, `longevity` or a free, non-blank title. `rating` integer 0–100 (`"50"` and `50.5` are `422`); `review` required, `""` or `null` both read back as `""`; no other fields. A JSON list is `422`. Empty (`{}`, `[]`, `null`) reads back as `null`, hence missing — never `[]` |
| `status` | adds `OWNED` | yes | owned with no intent to play it yet: outside the backlog. `status_counts` gains the key |
| `owned_on` | string[] | yes | connected services (client names, e.g. `STEAM`) whose import found the game owned; default `[]`; items ≤ 32 chars, distinct; `null` is `422` |
| `owned_platforms_ids` | int[] | yes | IGDB platforms the user owns the game on; default `[]`; positive, distinct; `null` is `422`. Unlike `platforms_ids` (the platforms of the entry) it says where the game is owned |
| `added_at` | datetime? | yes | When the game entered the collection, as the external service that imported it reports it — not when the entry was created here (`created_at`). Default `null`; a plain `YYYY-MM-DD` is accepted and stored as that day at `00:00:00+00:00` |
| `service_updated_at` | datetime? | yes | The entry's last change *on the external service* (its own "updated" date, not when the game was last played), untouched by writes made here. Same format and validation as `added_at` |

Both dates are imported by the linked-services sync, which merges them across services: a client sends `added_at` only when it is **earlier** than the stored one (the earliest sighting wins, since
several services may hold the same game) and `service_updated_at` only when it is **later**. A write that
changes nothing but these two leaves `updated_at` as it is and records no activity: a first import would
otherwise mark the whole library as just updated.

### Filters and sort

| Parameter | Values | Semantics |
|---|---|---|
| `filter[user]` | UUID | That user's library. A private profile that is not yours: `403 profile_private`. Invalid UUID: `422` |
| `current_user=true` | | The caller's library, even alongside `filter[user]` (unchanged) |
| `filter[has_review]` | `true` \| `false` | `true` = has a review: `review` non-empty, `rating_details` non-empty **or** `rating` set; `false` = all three empty. Other values: `422` |
| `filter[owned_on]` | service name | Entries whose `owned_on` contains it |
| `filter[game_id]` | int, or int[] (`filter[game_id][0]=1&filter[game_id][1]=2`) | Entries of that game, or of any of those games. Together with `filter[has_review]=true` and without `filter[user]` / `current_user=true`: **the reviews of that game by every user**, see below. Otherwise within the one library being read (unchanged) |
| `filter[added_at][gte\|lte]` | `YYYY-MM-DD` | Compares the day of `COALESCE(added_at, created_at)`, so an entry with no imported date is filtered by when it was created here |
| `filter[service_updated_at][gte\|lte]` | `YYYY-MM-DD` | Compares the day of `service_updated_at` itself: an entry with none is left out of a bounded span |
| `sort` | adds `review_updated_at`, `likes_count`, `added_at`, `service_updated_at` | e.g. `sort=-likes_count,-review_updated_at`. `sort=added_at` orders by `COALESCE(added_at, created_at)` (as its filter does); `sort=service_updated_at` puts entries with no date last, whichever direction |

Another user's entries are read-only: PATCH/DELETE stay `404`. `GET /library_entries/{id}` stays
limited to your own entries.

### A game's reviews

`GET /library_entries?filter[game_id]=<int>&filter[has_review]=true` lists the reviews of that game
by every user, the caller included. Left out: private profiles other than the caller's, and users in
a block with the caller in either direction. Every other filter, `sort` and pagination apply as
usual; `include=user` works as with `filter[user]`.

`meta` adds `average_rating` to `totalItems`: the mean `rating` (0–100) of all the entries matching
the same filters, every page included, rounded to 2 decimals; entries without a rating do not count;
`null` when none has one. It is present only in this mode.

### Example

```http
GET /api/library_entries?filter[user]=0199…&filter[has_review]=true&sort=-review_updated_at&include=user
```

```json
{"errors": [{"status": "403", "code": "profile_private", "title": "An error occurred",
  "detail": "This profile is private."}]}
```

(the answer when profile `0199…` is private)

```http
GET /api/library_entries?filter[game_id]=1942&filter[has_review]=true&sort=-likes_count,-review_updated_at&include=user
```

```json
{"data": [{"id": "12", "type": "LibraryEntry", "attributes": {
    "game_id": 1942, "user_id": "0199…", "rating": 90, "review": "Great", "review_spoiler": false,
    "likes_count": 4, "liked_by_me": false, "comments_count": 1,
    "review_updated_at": "2026-10-20T18:00:00+02:00"},
   "relationships": {"user": {"data": {"type": "User", "id": "0199…"}}}}],
 "included": [{"id": "0199…", "type": "User", "attributes": {"nickname": "maicol"}}],
 "meta": {"totalItems": 1, "itemsPerPage": 30, "currentPage": 1, "average_rating": 90}}
```

---

## Statistics: `GET /users/{id}/stats`

**Plain JSON**, not JSON:API: a computed summary, not a resource. Ability `library`. A private
profile that is not yours: `403 profile_private`.

`?year=YYYY` (1900–9999, otherwise `422`) limits it to that year's entries. An entry belongs to the
year of its `end_date`, else of its `start_date`, else of the moment it was added.

| Field | Type | Content |
|---|---|---|
| `status_counts` | `{STATUS: int}` | every `status` key, zeros included |
| `completion_status_counts` | `{COMPLETION_STATUS: int}` | every `completion_status` key, zeros included |
| `owned_count` | int | entries with `owned = true` |
| `total_played_time` | int | sum of `played_time`, in the same unit |
| `average_rating` | float? | mean of the existing ratings, 2 decimals; null without ratings |
| `rating_histogram` | int[11] | bucket `N` counts ratings in `[10N, 10N+10)`; 100 goes into bucket 10 |
| `platforms` | `[{platform_id, entries_count, played_time}]` | per IGDB platform, sorted by id; a platform repeated within an entry counts once |
| `completed_by_year` | `{"YYYY": int}` | `COMPLETED` entries by year of `end_date` |
| `started_by_year` | `{"YYYY": int}` | entries by year of `start_date` |
| `reviews_count` | int | entries with a review (`review` or `rating_details` non-empty, or `rating` set) |

The result is cached per user and year. Any write to an entry invalidates it immediately; bulk
changes made outside the model show up within a day.

```json
{"status_counts": {"PLAYING": 1, "COMPLETED": 2, "PAUSED": 0, "ABANDONED": 0, "BACKLOG": 1},
 "completion_status_counts": {"MAIN_STORY": 1, "FULL_100": 1, "…": 0},
 "owned_count": 2, "total_played_time": 90, "average_rating": 79.17,
 "rating_histogram": [0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1],
 "platforms": [{"platform_id": 6, "entries_count": 2, "played_time": 80}],
 "completed_by_year": {"2024": 1, "2026": 1}, "started_by_year": {"2025": 1},
 "reviews_count": 2}
```

---

## Year in review: `GET /users/{id}/wrapped?year=YYYY`

**Plain JSON**, with the same ability, visibility and caching rules as the statistics. `year` is
required (1900–9999, otherwise `422`).

Unlike the statistics, played time counts what was played **in the year**. The server logs every
change of an entry's `played_time`. The first time known for an entry is a baseline that was played
earlier. That covers a creation with time, a change from null or 0, and an import's lifetime total,
and it is dated like the statistics place the entry (`end_date`, else `start_date`, else when it was
added). Every later change is dated when it happens. Totals stored before the log existed are
baselines too, so before 2027 the yearly figures are approximate.

| Field | Type | Content |
|---|---|---|
| `year` | int | the requested year |
| `played_time` | int | minutes played in the year |
| `played_games_count` | int | games with time played in the year |
| `top_games` | `[{game_id, played_time}]` | the 5 most played, most first |
| `monthly_played_time` | int[12] | minutes per month, January first |
| `platforms` | `[{platform_id, played_time}]` | most played first; a game on several platforms counts on each |
| `added_count` | int | entries added in the year |
| `started_count` | int | entries with `start_date` in the year |
| `completed` | `[{game_id, end_date}]` | `COMPLETED` entries with `end_date` in the year, in that order |
| `top_rated` | `[{game_id, rating}]` | the 5 best rated entries of the year (statistics membership), best first |
| `average_rating` | float? | mean rating of the year's entries, 2 decimals |
| `reviews_count` | int | `reviewed` activities in the year |
| `monthly_activities` | int[12] | activities per month, January first |

Activities that aren't library writes (lists, follows) don't invalidate the cache, so they show up
within a day.

---

## List and ListItem

Resource types `List` (integer id) and `ListItem` (integer id). Ability `library`.

### Endpoints

| Method and path | Access |
|---|---|
| `GET /lists` | Your lists, private ones included |
| `GET /lists?filter[user]=<uuid>` | That user's **public** lists; private profile: `403 profile_private` |
| `GET /lists/{id}` | Yours, or public on a visible profile. Someone else's private list: `404`. Private profile: `403 profile_private` |
| `POST /lists` | Creates a list of yours |
| `PATCH /lists/{id}`, `DELETE /lists/{id}` | Owner only; `404` for anyone else. Deleting also deletes its games |
| `GET /list_items?filter[list]=<id>` | The games of a list, under the list's rules (someone else's private list: empty `data`) |
| `GET /list_items` | Without `filter[list]`: the games of all your lists |
| `GET /list_items/{id}` | As the list holding it |
| `POST /list_items` | Adds a game to one of **your** lists |
| `PATCH /list_items/{id}`, `DELETE /list_items/{id}` | List owner only; `404` for anyone else |
| `POST /lists/{id}/reorder` | **Plain JSON**, owner only (otherwise `404`): see below |

### `List` attributes

| Attribute | Type | Writable | Constraints |
|---|---|---|---|
| `name` | string | yes | required on creation, max 100 |
| `description` | string? | yes | max 5000 |
| `visibility` | `public` \| `private` | yes | default `public` |
| `is_ranked` | bool | yes | default `false`; a real JSON boolean, not `"true"` |
| `tiers` | `[{id, label, color}]`? | yes | null for a plain list. For a tier list, at most 10 tiers, best first: `id` is a string of at most 36 chars, unique in the list; `label` is at most 30 chars; `color` is `#RRGGBB`. When a tier is removed, its games go back to no tier |
| `items_count` | int | no | |
| `likes_count`, `liked_by_me`, `comments_count` | int, bool, int | no | as on `LibraryEntry` |
| `user_id` | uuid | no | always the caller on creation |
| `created_at`, `updated_at` | datetime | no | reordering touches `updated_at` |

Relationships: `user` (User), `items` (ListItem, in `position` order). `include=user,items`.

### `ListItem` attributes

| Attribute | Type | Writable | Constraints |
|---|---|---|---|
| `list_id` | int | on creation only | required, must be one of your lists (otherwise `422`) |
| `game_id` | int | on creation only | required, positive integer; unique within the list (`422` if already there). The game need not be in the library |
| `position` | int | yes | ≥ 0; when omitted on creation it goes last (last + 1). Not unique: ties fall back to creation order |
| `note` | string? | yes | max 2000 |
| `tier` | string? | no | the `id` of the list's tier holding the game; null when unranked. Only the reorder sets it |
| `created_at`, `updated_at` | datetime | no | |

Relationship: `list`. `include=list`. To move a game to another list, delete and recreate it.
Relationships are not writable: use `list_id`.

### Filters and ordering

| Parameter | Resource | Semantics |
|---|---|---|
| `filter[user]` | `List` | uuid; that user's public lists instead of yours |
| `current_user=true` | `List` | always yours, even alongside `filter[user]` |
| `filter[contains_game]` | `List` | IGDB id; only the lists holding the game, among those already selected (yours, or the public ones of `filter[user]`) |
| `filter[list]` | `ListItem` | the list id |

`List` is ordered by creation; `ListItem` by `position`, then creation. Standard pagination.

### Reordering

```http
POST /api/lists/12/reorder
Content-Type: application/json

{"ids": [31, 29, 30]}
```

`ids` holds **every** id of the list's games, once each, in the desired order: the index in the
array becomes `position` (from 0). Answers `204`. Transactional: if `ids` does not match the list's
games exactly (missing, duplicated, from other lists, not integers) the answer is `422` and nothing
changes.

A tier list can also send `tiers`, parallel to `ids`: the tier `id` of each game, or null for
unranked (`{"ids": [31, 29, 30], "tiers": ["s", "s", null]}`). Without `tiers` the games keep their
tiers. If `tiers` has a different length from `ids`, or names a tier the list doesn't have, the
answer is `422`.

### Errors

`404` unknown list/game, someone else's private one, or a write to someone else's list · `403
profile_private` · `403` token without `library` · `422` validation.

### Example

```http
POST /api/list_items
Content-Type: application/vnd.api+json

{"data": {"type": "ListItem", "attributes": {"list_id": 12, "game_id": 1942, "note": "The best"}}}
```

```json
{"data": {"id": "31", "type": "ListItem", "attributes": {
  "list_id": 12, "game_id": 1942, "position": 3, "note": "The best",
  "created_at": "2026-10-17T16:00:00+02:00", "updated_at": "2026-10-17T16:00:00+02:00"},
  "relationships": {"list": {"data": {"type": "List", "id": "12"}}}}}
```

---

## Follow and Block

Resource types `Follow` and `Block` (integer ids), ability `profile`. Both are the caller's own:
the collection lists only theirs, and someone else's is a `404`.

| Method and path | Effect | Errors |
|---|---|---|
| `GET /follows` | Whom the caller follows; `filter[followable_id]=<uuid>` tells whether they follow that user | |
| `POST /follows` | Follow `followable_id` | `422 cannot_follow_self` · `403 profile_private` · `403 user_blocked` · `422` unknown or already followed user |
| `GET /follows/{id}`, `DELETE /follows/{id}` | Read, unfollow. Unfollowing is always allowed, even once the profile is private or in a block | `404` |
| `GET /blocks` | Whom the caller blocked | |
| `POST /blocks` | Block `blocked_id`; also ends the follows in both directions | `422 cannot_block_self` · `422` unknown or already blocked user |
| `GET /blocks/{id}`, `DELETE /blocks/{id}` | Read, unblock. Follows are not restored | `404` |

| Resource | Attribute | Type | Writable | Notes |
|---|---|---|---|---|
| `Follow` | `followable_id` | uuid | on creation | the followed user |
| `Follow` | `user_id` | uuid | no | the follower, always the caller |
| `Follow` | `created_at`, `updated_at` | datetime | no | |
| `Block` | `blocked_id` | uuid | on creation | the blocked user |
| `Block` | `user_id` | uuid | no | the blocker, always the caller |
| `Block` | `created_at` | datetime | no | |

Relationships: `Follow.followable` (User), `Block.blocked` (User, public card only), `Block.user` (the caller).
`include=followable` / `include=blocked`. Relationships are not writable: use the id attributes.

A follow survives the followed profile turning private: it just shows nothing until it is public
again. A block in either direction makes each user invisible to the other: profile (`403
user_blocked`), library, lists, statistics, followers/following, activities, search and feed. Who
blocked whom is never exposed to anyone else.

```http
POST /api/follows
Content-Type: application/vnd.api+json

{"data": {"type": "Follow", "attributes": {"followable_id": "0199…"}}}
```

```json
{"data": {"id": "12", "type": "Follow", "attributes": {"followable_id": "0199…",
  "user_id": "0198…", "created_at": "2026-10-17T16:00:00+02:00",
  "updated_at": "2026-10-17T16:00:00+02:00"},
  "relationships": {"followable": {"data": {"type": "User", "id": "0199…"}}}}}
```

To unfollow from a profile page: `GET /follows?filter[followable_id]=0199…`, then `DELETE` the
returned id.

---

## Report

Resource type `Report`, ability `profile`. At most 10 per minute.

| Method and path | Access |
|---|---|
| `POST /reports` | Anyone, including about a user they are in a block with |
| `GET /reports/{id}` | The author only (`404` for anyone else) |

| Attribute | Type | Writable | Constraints |
|---|---|---|---|
| `reportable_type` | `user` \| `library_entry` \| `list` \| `comment` | yes | required |
| `reportable_id` | string | yes | required; the id **as a string**, UUID for users. Must exist |
| `reason` | `spam` \| `harassment` \| `hate_speech` \| `spoiler` \| `inappropriate` \| `impersonation` \| `other` | yes | required |
| `note` | string? | yes | max 1000 |
| `user_id` | uuid | no | the author, always the caller |
| `created_at`, `updated_at` | datetime | no | |

One report per author and subject: a second one is `422`. Errors: `422` validation, `429` too many.

```http
POST /api/reports
Content-Type: application/vnd.api+json

{"data": {"type": "Report", "attributes": {"reportable_type": "list", "reportable_id": "12",
  "reason": "spam", "note": "Advertising"}}}
```

```json
{"data": {"id": "3", "type": "Report", "attributes": {"user_id": "0199…", "reportable_type": "list",
  "reportable_id": "12", "reason": "spam", "note": "Advertising",
  "created_at": "2026-10-17T16:00:00+02:00", "updated_at": "2026-10-17T16:00:00+02:00"}}}
```

---

## Activity

Resource type `Activity`, integer id, read-only. Ability `library`. Recorded by the server, for
private profiles too; filtered when read.

| Method and path | Content |
|---|---|
| `GET /activities` | The caller's own |
| `GET /activities?filter[user]=<uuid>` | That user's. `403 profile_private` / `403 user_blocked` |
| `GET /activities?filter[feed]=true` | Those of the users the caller follows, leaving out private profiles and users in a block with the caller |
| `GET /activities/{id}` | One activity |

Always newest first. `sort=-created_at` may be sent explicitly; any other sort is ignored, as on
every resource. Standard
pagination. Activities about someone else's private list are never shown, nor is "A followed B"
when B is in a block with the caller.

### Attributes

| Attribute | Type | Content |
|---|---|---|
| `verb` | string | see below |
| `subject_type` | `library_entry` \| `list` \| `user` | the kind of subject |
| `payload` | object | what the activity renders from, by verb (below) |
| `created_at` | datetime | when it happened first |
| `updated_at` | datetime | when it was last folded (see grouping) |

Relationships: `user` (who did it), `subject` (polymorphic: `LibraryEntry`, `List` or `User`).
`include=user,subject`.

| `verb` | `subject_type` | `payload` |
|---|---|---|
| `library_added` | `library_entry` | `game_id`, `status` |
| `status_changed` | `library_entry` | `game_id`, `old`, `new` (statuses) |
| `completed` | `library_entry` | `game_id`, `completion_status` (may be missing) |
| `rated` | `library_entry` | `game_id`, `rating` |
| `reviewed` | `library_entry` | `game_id`, `review_spoiler`. When `review` or `rating_details` changes and one of them is non-empty; a rating alone gives only `rated` |
| `list_created` | `list` | `name` |
| `list_item_added` | `list` | `name`, `game_ids` (every game added during the grouping window) |
| `followed` | `user` (the followed one) | `nickname` |
| `library_imported` | `user` (the importer) | `batch`, `count` |

### Grouping

The same user repeating the same verb on the same subject within **30 minutes** of the activity's
`created_at` updates that activity instead of creating a new one: the payload becomes the latest,
except `old`, which keeps the first value (so PLAYING → PAUSED → ABANDONED reads `old: PLAYING, new:
ABANDONED`).

### Deletion

Deleting an entry or a list deletes its activities. Unfollowing (also through a block) deletes the
`followed` activity.

### Library imports

When a connected service syncs many entries, send the header

```
X-Library-Import: <batch id>
```

on **every** `library_entries` write (POST/PATCH/DELETE) of that sync, with the same id for the
whole sync: 1–64 characters among letters, digits, `_` and `-` (otherwise `422
invalid_import_batch`), e.g. a UUID generated when the sync starts. Those writes record no
activity of their own. Each entry they **create** counts into one `library_imported` activity per
batch, `payload: {"batch": "<id>", "count": N}`. Updates within the batch count nothing. A new
sync must use a new id.

### Example

```http
GET /api/activities?filter[feed]=true&include=user,subject
```

```json
{"links": {"self": "/api/activities?filter%5Bfeed%5D=true&include=user%2Csubject"},
 "meta": {"totalItems": 1, "itemsPerPage": 30, "currentPage": 1},
 "data": [{"id": "41", "type": "Activity", "attributes": {
   "verb": "status_changed", "subject_type": "library_entry",
   "payload": {"old": "PLAYING", "game_id": 1942, "new": "COMPLETED"},
   "created_at": "2026-10-17T16:00:00+02:00", "updated_at": "2026-10-17T16:12:00+02:00"},
   "relationships": {"user": {"data": {"type": "User", "id": "0199…"}},
     "subject": {"data": {"type": "LibraryEntry", "id": "77"}}}}],
 "included": ["…"]}
```

---

## Reaction (likes)

Resource type `Reaction`, integer id, ability `profile`. A like is the reaction `like`. Each user
has **one** reaction per subject: change it with PATCH. Only the caller's own are listed or
writable (someone else's: `404`).

| Method and path | Effect |
|---|---|
| `GET /reactions?filter[reactable_type]=…&filter[reactable_id]=…` | The caller's reaction to that subject, if any (to unlike, or to change it) |
| `POST /reactions` | React. Already reacted: `422` |
| `PATCH /reactions/{id}` | Change `type` |
| `DELETE /reactions/{id}` | Take it back (also removes the notification it sent) |

| Attribute | Type | Writable | Constraints |
|---|---|---|---|
| `reactable_type` | `library_entry` \| `list` \| `comment` | on creation | |
| `reactable_id` | int | on creation | must exist and be visible to the caller |
| `type` | string | yes | `like` on reviews and lists; on comments `like` or **any single emoji** (one grapheme: skin tones, ZWJ sequences, flags and keycaps included) |
| `user_id` | uuid | no | always the caller |
| `created_at`, `updated_at` | datetime | no | |

Relationship: `reactable`. A library entry needs a review (`422 review_required`); the subject
must be visible (`403 profile_private`, `403 user_blocked`, `404` for someone else's private
list).

```http
POST /api/reactions
Content-Type: application/vnd.api+json

{"data": {"type": "Reaction", "attributes": {"reactable_type": "comment", "reactable_id": 7, "type": "🔥"}}}
```

---

## Comment

Resource type `Comment`, integer id, ability `profile`. A comment is on a review (library entry
with a review), a list, or another comment: a **reply is a comment on a comment**, to any depth.
Comments are published immediately.

| Method and path | Access |
|---|---|
| `GET /comments?filter[commentable_type]=…&filter[commentable_id]=…` | The comments directly on that subject (the roots of a review or list, or the replies of a comment). Both filters are **required** (`422` otherwise) |
| `GET /comments/{id}` | One comment |
| `POST /comments` | Comment or reply |
| `PATCH /comments/{id}` | Author only (`404` otherwise): `comment`, `spoiler` |
| `DELETE /comments/{id}` | Author, or owner of the review/list the thread is about (`403` otherwise). Deletes the comment **with all its replies**, their reactions and notifications |

Reading follows the thread's subject: a hidden review or list hides its comments (`403
profile_private` / `user_blocked`, `404`). Comments by users in a block with the caller are left
out, and so are the replies below them. A private profile's comments on public content stay
visible, with its public card.

| Attribute | Type | Writable | Constraints |
|---|---|---|---|
| `comment` | string | yes | required on creation, max 2000. Stored with profanity masked by `*` (Italian and English) |
| `spoiler` | bool | yes | default `false`; a real JSON boolean |
| `commentable_type` | `library_entry` \| `list` \| `comment` | on creation | |
| `commentable_id` | int | on creation | must exist and be visible; a library entry needs a review (`422 review_required`) |
| `user_id` | uuid | no | the author, always the caller on creation |
| `edited` | bool | no | the text or spoiler changed after posting |
| `replies_count` | int | no | direct replies, minus those by users in a block with the caller |
| `reactions_summary` | `[{type, count}]` | no | count per reaction type, most used first, e.g. `[{"type": "❤️", "count": 2}, {"type": "like", "count": 1}]`; `[]` without reactions |
| `my_reaction` | string? | no | the caller's reaction type |
| `created_at`, `updated_at` | datetime | no | |

Relationships: `user` (the author), `commentable` (LibraryEntry, List or Comment).
`include=user,commentable`. Sort: by creation, oldest first (`sort=created_at`, the only one).

```http
POST /api/comments
Content-Type: application/vnd.api+json

{"data": {"type": "Comment", "attributes": {"commentable_type": "comment", "commentable_id": 7,
  "comment": "Totally agree", "spoiler": false}}}
```

```json
{"data": {"id": "8", "type": "Comment", "attributes": {"comment": "Totally agree",
  "spoiler": false, "commentable_type": "comment", "commentable_id": 7, "user_id": "0199…",
  "edited": false, "replies_count": 0, "reactions_summary": [],
  "created_at": "2026-10-17T16:00:00+02:00", "updated_at": "2026-10-17T16:00:00+02:00"},
  "relationships": {"user": {"data": {"type": "User", "id": "0199…"}},
    "commentable": {"data": {"type": "Comment", "id": "7"}}}}}
```

(`my_reaction` is null, hence missing.)

### Cascades

Clearing a review (`review`, `rating_details` and `rating` all empty) deletes its likes and comments;
while any one of them remains they stay. Deleting a library
entry, a list or a comment deletes its reactions, comments (replies included) and the
notifications about it.

---

## Notification

Resource type `Notification`, UUID id, ability `profile`. The caller's own only (`404`
otherwise). Newest first, standard pagination.

| Method and path | Effect |
|---|---|
| `GET /notifications` | All; `filter[unread]=true\|false` for unread or read ones only |
| `GET /notifications?filter[unread]=true` | Also the **unread count**: `meta.totalItems` |
| `GET /notifications/{id}` | One |
| `PATCH /notifications/{id}` | `{"is_read": true}` or `false`; nothing else is writable (`422`) |
| `POST /notifications/read-all` | **Plain JSON**, marks every one read, `204` |

| Attribute | Type | Content |
|---|---|---|
| `type` | string | see below |
| `data` | object | `actor` `{id, nickname, picture}`, `subject_type`, `subject_id`, plus the type's keys |
| `is_read` | bool | writable |
| `read_at` | datetime? | |
| `created_at`, `updated_at` | datetime | |

| `type` | Recipient | `subject_type` | Extra keys in `data` |
|---|---|---|---|
| `new_follower` | the followed user | null | |
| `review_liked` | the review's owner | `library_entry` | `game_id`, `reaction_id` |
| `review_commented` | the review's owner | `library_entry` | `game_id`, `comment_id` |
| `list_liked` | the list's owner | `list` | `list_name`, `reaction_id` |
| `list_commented` | the list's owner | `list` | `list_name`, `comment_id` |
| `comment_replied` | the author of the comment replied to | `comment` | `comment_id` (the reply) |
| `comment_reacted` | the comment's author | `comment` | `reaction`, `reaction_id` |
| `mention` | each user named `@nickname` in a new comment | `comment` | `comment_id` (the comment) |
| `followed_user_activity` | each follower of the activity's user | the activity's | `activity_id`, `verb`, `game_id`, `game_name`, `list_name` |
| `badge_earned` | the user who earned it | null | `badge` (the badge key, as in the `badge_earned` activity) |

Nobody is notified of their own actions, nor by a user they are in a block with. Taking back a
reaction or deleting a comment deletes its notification; deleting content deletes the
notifications about it.

**`mention`**: on comment creation only, every distinct
`@nickname` (case-insensitive, `@` at the start or after a non-word character) naming an existing
user who can read the thread. Only the first 10 distinct nicknames of a comment count. Someone already notified about the same
comment (`review_commented`, `list_commented`, `comment_replied`) gets only that one.

**`followed_user_activity`**: one per follower, only for the
verbs `completed`, `reviewed` (subject `library_entry`) and `list_created` (subject `list`), and
only when the follower can see the subject. `game_name` is the IGDB name for the push body and the
list; `game_id`/`game_name` are null for `list_created`, `list_name` for the others. Deleting the
activity deletes these notifications.

**`badge_earned`**: sent with the `badge_earned` activity (which the server does not record yet), to
the user who earned the badge; the only type about one's own action, so its `actor` is that user.

```json
{"data": [{"id": "9f1c…", "type": "Notification", "attributes": {"type": "review_liked",
  "data": {"actor": {"id": "0199…", "nickname": "fan", "picture": "https://…"},
    "subject_type": "library_entry", "subject_id": 77, "reaction_id": 5, "game_id": 1942},
  "is_read": false, "created_at": "2026-10-17T16:00:00+02:00",
  "updated_at": "2026-10-17T16:00:00+02:00"}}],
 "meta": {"totalItems": 1, "itemsPerPage": 30, "currentPage": 1}}
```

### Push (FCM)

Every notification is also pushed to the recipient's devices through Firebase Cloud Messaging; only the Android app
registers one.

| Method and path | Effect |
|---|---|
| `POST /device-tokens` | **Plain JSON** `{"token": "<FCM token>", "platform": "android"}`, ability `profile`; any `2xx` |

- Upsert by `token`: the app sends it on every start and whenever FCM rotates it. A token tied to another user moves to
  the caller.
- No unregister call: on sign-out the app deletes its FCM token, as the bearer is already gone. Delete a token when FCM
  answers `UNREGISTERED` (or `INVALID_ARGUMENT` for it) to a send; deleting the account deletes its tokens.
- Send a `notification` message (title and body), so Android shows it even when the app is not running. Tapping it
  opens the notifications list; one received in the foreground refreshes the unread badge.
- Name the notification's Android channel in `android.notification.channel_id`. The user turns each channel on or
  off in the system settings (the app has no notification settings of its own), so the mapping must match the app's
  `NotificationChannel.ofNotificationType`:

  | `type` | `channel_id` |
  |---|---|
  | `new_follower` | `followers` |
  | `mention` | `mentions` |
  | `followed_user_activity` | `following` |
  | `badge_earned` | `badges` |
  | every other | `social` |

  Without one Android uses `social`. Also send the `data` keys `type` (the notification `type`) and
  `notification_id`: in the foreground the app shows the push itself, on the channel of `type`, and
  `notification_id` keeps two pushes from replacing each other.

---

## Account

**Plain JSON**, ability `profile`, the caller's own account.

| Method and path | Effect |
|---|---|
| `DELETE /account` | Deletes the account for good, answers `204` |
| `GET /account/export` | Downloads every piece of the caller's data as one JSON file (`Content-Disposition: attachment; filename="gamerlogue-export.json"`) |

Deletion removes the user and all of their data: library (and the likes, comments and activities
on it), lists, comments (with the replies others wrote below them), reactions, follows in both
directions, blocks, reports they wrote, notifications they received or caused,
activities, API tokens, refresh tokens, web sessions and identity-provider links. Reports **about**
the user are kept for moderation. After it, every token of the user answers `401`.

The export holds `exported_at` and `profile`, `library`, `lists` (with `items`), `comments`,
`reactions`, `following` and `followers` (user ids), `blocked` (user ids), `reports` and `settings`
(the shared app settings by key, their values as JSON text).

```json
{"exported_at": "2026-10-17T16:00:00+02:00",
 "profile": {"id": "0199…", "email": "me@example.com", "nickname": "maicol", "…": "…"},
 "library": [{"id": 77, "game_id": 1942, "status": "COMPLETED", "…": "…"}],
 "lists": [{"id": 12, "name": "Top", "items": [{"game_id": 1942, "position": 0}]}],
 "comments": [], "reactions": [], "following": ["0198…"], "followers": [], "blocked": [],
 "reports": [], "settings": {"RATING_SCALE": "\"TEN\""}}
```

### Shared app settings

| Method and path | Effect |
|---|---|
| `GET /account/settings?since=N` | The settings changed after revision `N` (all without it) and the caller's current revision |
| `PATCH /account/settings` | Writes settings and answers their new `revision`; `409` with the current one when `revision` isn't it |

```json
{"revision": 12, "settings": [
  {"key": "service.STEAM.librarySync", "value": "\"true\""},
  {"key": "RATING_SCALE", "value": null}]}
```

Both bodies have this shape. `value` is **JSON as text**, which the server stores without reading it;
`null` is a deleted setting, still listed so that every device hears of it. The revision is one
counter per user, `0` before the first write. On a `409` the client reads the changes, merges them
and writes again. Keys match `[A-Za-z0-9_./-]{1,100}`; at most 500 per user, 5,000,000 characters a
value; 120 requests per minute (`429`).

---

## Review site scores: `GET /games/{igdbId}/review_scores`

**Plain JSON**. Unlike the rest, **no authentication**: the game detail is visible signed out and
the data is public. Rate-limited to 60 requests a minute per IP. `{igdbId}` is a positive integer;
a game IGDB does not know is `404`.

The game's averages on Metacritic and OpenCritic, looked up by the server from the IGDB game's name
(fetched by the server itself, never taken from the client, so a cache entry can't be poisoned)
and, to tell same-named games apart, its first release year. A site with no match is `null`; a
site that fails is `null` too, not an error for the whole response. Inside a site, `critics` and
`users` are each `null` when the site has no such score yet.

A score is `{score, count, url}`: `score` 0–100 (sites on a 0–10 scale are multiplied by 10), `count`
the reviews or ratings behind it, `url` the page listing them.

| Field | Content |
|---|---|
| `metacritic.critics` | the Metascore |
| `metacritic.users` | the User Score |
| `opencritic.critics` | the Top Critic Average |
| `opencritic.users` | always `null`: OpenCritic publishes no player average |

Sources (Metacritic's public and keyless, checked 2026-11-29):
- Metacritic game: `GET backend.metacritic.com/finder/metacritic/search/{name}/web?mcoTypeId=13`
  → `data.items[]` with `type: game-title`, `title`, `slug`, `premiereYear`.
- Metacritic critics: `composer/metacritic/pages/games/{slug}/web`, the first `criticScoreSummary`
  (all platforms) → `score` (null = none yet), `reviewCount`; `url` =
  `https://www.metacritic.com/game/{slug}/critic-reviews/`. The
  `reviews/metacritic/critic/games/{slug}/stats/web` endpoint is one platform's only.
- Metacritic users: `GET reviews/metacritic/user/games/{slug}/stats/web` is the **lead platform's
  only** (checked on Hades: same id and 5758 ratings as `…/platform/pc/stats/web`, while Switch alone
  has 995), and Metacritic publishes no user aggregate across platforms, its own site included. So
  the server asks `reviews/metacritic/user/games/{slug}/platform/{platform}/stats/web` for every
  platform of the product (`data.item.platforms[].slug` in the composer document) and answers the
  average weighted by ratings: `count` is their sum, `score` = Σ(score × ratings) / count × 10,
  rounded. Platforms with no ratings (`reviewCount` 0) are left out; none left = `null`. `url` =
  `https://www.metacritic.com/game/{slug}/user-reviews/`, which the site opens on the lead platform.
- OpenCritic: the official API through RapidAPI (`opencritic-api.p.rapidapi.com`, key in the
  server's `OPENCRITIC_RAPIDAPI_KEY`; without one `opencritic` is `null`). `GET game/search?criteria=`
  → `[{id, name, dist}]`, then `GET game/{id}` → `topCriticScore` (`-1` = none: `null`; rounded),
  `numTopCriticReviews` (the reviews behind that average, not `numReviews`, which counts every
  review), `url`, `firstReleaseDate` (ISO-8601); reviews page = `url` + `/reviews`. Checked
  live on 2026-11-30.

Matching: titles compared lowercased, transliterated to ASCII and reduced to `[a-z0-9]` (`™`, `®`
dropped). A result must also be released within a year of IGDB's first release (when IGDB has
one), even when it is the only same-titled one: both sites list only the 2020 Hades, which must not
lend its scores to IGDB's 1995 one. None, or more than one: `null`.

Cache, per game and per site: a match for 24 hours, a miss (no game, or a 4xx other than 429) for 6
on Metacritic. On OpenCritic a miss costs a search, so it is kept for 6 hours only from a week before
the IGDB release to a month after, when the game and its reviews arrive, and otherwise for 7 days
(less if that would run into the window). A timeout, a 5xx or a 429 is not cached: the next
request asks again, after the `Retry-After` of a 429 that has one.

OpenCritic's free plan allows 25 searches and 200 requests a day, shared by every user. The id
matched to a game is kept for 30 days, so a refresh costs a `game/{id}` and no search. Every
response's `X-RateLimit-Searches-Remaining` / `X-RateLimit-Requests-Remaining` is read: at `0` the
server stops searching (games already matched still refresh) or stops calling OpenCritic at all,
until the matching `*-Reset`. Cached scores are served either way; the rest is `null`, uncached.

```json
{"metacritic": {"critics": {"score": 93, "count": 61,
                            "url": "https://www.metacritic.com/game/hades/critic-reviews/"},
                "users": {"score": 86, "count": 7858,
                          "url": "https://www.metacritic.com/game/hades/user-reviews/"}},
 "opencritic": {"critics": {"score": 93, "count": 140,
                            "url": "https://opencritic.com/game/9134/hades/reviews"},
                "users": null}}
```

---

## Site times to beat: `GET /games/{igdbId}/time_to_beat`

**Plain JSON**, **no authentication**, same rate limit and same `404` as `review_scores`.

The game's average completion times on HowLongToBeat, looked up by the server from the IGDB game's
name and first release year with `review_scores`' matching rules (fetched server-side, never taken
from the client). No match, or a failing HLTB, is `null`; inside it, a time HLTB has no submissions
for is `null`. Times are **seconds**.

| Field | Content |
|---|---|
| `howlongtobeat.main` | Main Story (`comp_main`) |
| `howlongtobeat.main_extra` | Main + Extras (`comp_plus`) |
| `howlongtobeat.completionist` | Completionist (`comp_100`) |

Source: HowLongToBeat has no public API; the site's own search (the endpoint its Next.js bundle
calls, whose path and key change with deploys) answers games with `game_name`, `release_world`
and the `comp_*` averages in seconds (`0` = none: `null`). Not yet verified live. Cache as
Metacritic's: a match for 24 hours, a miss for 6; timeouts, 5xx and 429 not cached.

```json
{"howlongtobeat": {"main": 81000, "main_extra": 140400, "completionist": 343800}}
```

---

## Game subscriptions: `GET /games/{igdbId}/subscriptions?market=IT`

**Plain JSON**, **no authentication**, same rate limit as `review_scores`. `market` is an ISO 3166-1
alpha-2 region, case-insensitive, optional (default `US`); one the server doesn't track falls back
to `US`. The client sends the region of `LocalLocale`.

An array with one item per subscription whose catalog includes the game, `[]` when none does (never
a `404` for that; a `404` only comes from a server older than the endpoint, read as `[]`). `tiers`
come in a fixed order and hold only the tiers that include the game. Clients ignore services and
tiers they don't know, so adding more is not a breaking change.

| `service` | `tiers` |
|---|---|
| `xbox_game_pass` | `essential`, `premium`, `ultimate` (Ultimate catalog, console catalog or EA Play), `pc` (PC catalog or EA Play) |
| `playstation_plus` | `extra` (Game Catalog), `premium` (Game Catalog or Classics) |
| `ubisoft_plus` | `classics`, `premium` (Premium includes Classics); PC only |
| `ea_play` | `play`, `pro` (Pro includes Play); PC only |

Source: a daily server job reads Microsoft's Game Pass catalog lists (`catalog.gamepass.com/sigls`,
products mapped to IGDB through `external_games` source 11) and the PlayStation Store's PS Plus
categories (persisted GraphQL query), and caches one snapshot per market. Ubisoft+ and EA Play come
from IsThereAnyDeal's `games/subs` (server-side API key; IGDB → Steam appid → ITAD id), read per
request and cached per game like Metacritic; without a key the server leaves them out. Neither sends CORS
headers for other origins, so the client can't read them directly. PS Plus Essential's monthly
games have no catalog and are not covered.

```json
[{"service": "xbox_game_pass", "tiers": ["premium", "ultimate", "pc"]}, {"service": "playstation_plus", "tiers": ["extra", "premium"]}]
```

---

## Event streaming (WebSocket)

Live changes to an IGDB event's game list, pushed while the event runs. **Pusher protocol 7**
served by Laravel Reverb, **no authentication**: public channels only, same data as the `events`
IGDB proxy endpoint.

- Key: `GET /broadcasting`, **plain JSON**, **no authentication**, same rate limit as `review_scores`:
  `{"key": "<REVERB_APP_KEY>"}`, or `404` when the server has no Reverb configured (nothing to stream).
  The key is public (it is in every WebSocket URL) and differs per server, so the client reads it
  before each connection: the server can be changed in the app's settings.
- Connect: `wss://<API host>/app/<key>?protocol=7&client=<name>&version=<v>`. The server
  answers `pusher:connection_established`; answer its `pusher:ping` with `pusher:pong`, or send
  your own ping within the activity timeout (30 s).
- Subscribe: `{"event": "pusher:subscribe", "data": {"channel": "events.<igdbEventId>"}}`.
- Message: event name `games.updated`, `data` (a JSON-encoded **string**, as Pusher does):

```json
{"event_id": 42, "games": [1942, 7346]}
```

`games` is the event's **whole** game list after the change, IGDB game ids, not a diff: replace
the list, then fetch the games that are new to you. Send it straight to `games`, not through
`events`: the proxy serves `events` from a cache that may still hold the old list for a few seconds.

Only updates are pushed. Nothing is sent on subscribe: read the current list through the proxy
first, then rely on the channel. A dropped connection can miss a message: re-read the list after
reconnecting.

---

## Choices left to the server

| Topic | Choice |
|---|---|
| Nickname rules | 3–30 characters among Unicode letters, digits, `_`, `.`, `-`; unique regardless of case (unique index on `LOWER(nickname)`) |
| Nickname from the identity provider | Set only when the user has none and it is not taken; it no longer overwrites the one the user chose |
| `picture_edit_url` | There is a single OIDC provider: the URL is `OIDC_PICTURE_EDIT_URL`, null when not configured |
| Statistics format | Plain JSON, keys described above |
| Played time unit | `played_time` is in **minutes** (the app shows hours); statistics sum the value as is (`total_played_time`). Values saved before the switch are hours: they need a one-off ×60 migration server-side |
| Rating scale | 0–100, as the existing validation says; histogram in tens |
| Someone else's private list | `404` (its existence is not revealed); `403 profile_private` stays for private profiles |
| Reorder format | Plain JSON `{"ids": [...]}` with every id, `204` |
| Activity grouping window | 30 minutes from the activity's creation; `old` keeps the first value |
| Library imports | Header `X-Library-Import: <batch id>` on every write of a sync; one `library_imported` per batch counting the created entries |
| Type names | `reportable_type` and `subject_type` use `user`, `library_entry`, `list` (and `comment` from Phase 4) |
| Report reasons | `spam`, `harassment`, `hate_speech`, `spoiler`, `inappropriate`, `impersonation`, `other`; one report per author and subject |
| Follow and block | JSON:API resources `Follow` and `Block`; a duplicate is `422` |
| Self follow/block | `422` with `cannot_follow_self` / `cannot_block_self` |
| Likes | The `like` reaction of `/reactions`, not a separate `/likes` resource; one reaction per user and subject |
| Comment reactions | Any single emoji; the notification is `comment_reacted` (with the emoji) instead of `comment_liked` |
| Comment text | Attribute `comment`, max 2000; profanity masked with `*`, Italian and English dictionaries, nothing waits for approval |
| Threads | Replies are comments on comments, any depth; no `reply_to_user`; `comments_count` counts direct comments only |
| Comment deletion | Hard delete of the comment and its whole subtree; no soft-deleted placeholder |
| Unread count | `meta.totalItems` of `GET /notifications?filter[unread]=true` |
| Account endpoints | Plain JSON: `DELETE /account`, `GET /account/export`, `GET`/`PATCH /account/settings` |

## Not implemented or deferred

- Push notifications (out of scope by request).
- A moderation interface: reports are only stored.
- Statistics by genre or developer: computed by the client from IGDB, as requested.
- Removing a game from a list does not shrink the `game_ids` of an earlier `list_item_added`.
- `filter[contains_game]` looks among the caller's lists, or the public ones of `filter[user]`;
  not across every public list.
- Bulk library changes made outside the API (not through models) refresh the statistics within a
  day.
- The web route of `soved/laravel-gdpr` (`POST /gdpr/download`) predates this work and is unused
  by the client; `GET /account/export` is the export.

## Differences from the existing contract

- `GET /users/{id}` for another user: `404` before, now `200` under the visibility rules.
- The owner gets `email` (never exposed before) and `email_verified_at`.
- On a private profile, others no longer see `first_name`, `last_name`, `created_at`, `updated_at`.
- The OIDC login no longer overwrites `nickname` on every sign-in.
- `User` gains `followers_count`, `following_count`, `is_followed_by_me`, `follows_me` (additions).
- `LibraryEntry` and `List` gain `likes_count`, `liked_by_me`, `comments_count` (additions).

All the other changes are new attributes, resources and endpoints.

Everything else (pagination, `current_user=true`, `library_entries` filters and sorts, date format,
generic errors) is unchanged.

Note: `page[offset]` is currently accepted by API Platform as a page number (`page[offset]=2` ≡
`page=2`), not rejected. It stays that way.
