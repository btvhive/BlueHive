# themed

The sidebar's **Themed Content**: a page of themed rows (Lifetime, Nostalgia,
Black Storytelling, Martial Arts, Sword and Sorcery), and behind each row's
title a full grid of that theme. The server builds the rows and their daily
order (`/api/themed-content`, `bluehive_plugin/themed_content.py` and
`themed_content.json` on the backend).

Split into folders on 2026-11-29 (v715), the way `details/` was: the two
Activities at the top, then one folder per page and one for what both share.

| File | Holds |
|---|---|
| ThemedContentActivity.kt | `openThemedContentScreen` (HomeSidebar calls it) and the Activity for the rows page |
| ThemeGridActivity.kt | `openThemeGridScreen` and the Activity for one theme's grid |
| **data/** | |
| ThemedContentModels.kt | `ThemeRow`, `ThemeCounts`, `ThemedContentResponse` (Gson fills them; `proguard-rules.pro` keeps them by name) |
| ThemedContentApi.kt | `THEME_PAGE` and `fetchThemePage`: one page of a theme |
| OpenTitleDetails.kt | opening a title's details page, the Media Catalog's way (prefetch included) |
| CardText.kt | a card's date and length lines |
| **shared/** | |
| BackLeaves.kt | one press of Back leaves either page |
| ThemedEmptyState.kt | "Nothing here" / "Failed to load" |
| ThemedPageLook.kt | the page title's place, the poster card column, the tagline colour |
| (utilities/TopFade.kt) | `Modifier.topFade`: what scrolls up under the title fades out over 24 dp (both pages, Media Catalog, Favorites, Watch History; comes in with the scroll). Paints the page background over the strip instead of masking a layer -- the layer cost the AFTMM 2-7 ms a frame |
| **rows/** (the Themed Content page) | |
| ThemedContentScreen.kt | root: loads the rows, the stack that slides on the home shelves' spring, what each key does |
| RowsLayout.kt | every number of the rows page (rows, frame pieces, card strip, how the rows move) |
| RowState.kt | one row's state, `NoFocusScroll`, and `rowScrollTarget` (when a row slides; unit-tested in `RowScrollTargetTest`) |
| ThemeShelf.kt | one row: its title, the frame pieces and the cards between them |
| ThemeHeader.kt | a row's title and its "See all ›" chip |
| WideCard.kt | the wide 3D backdrop card, its white glow and the dim on cards the remote is not on |
| **grid/** (one theme, all its titles) | |
| ThemeGridScreen.kt | root: pages of titles, the 7-across grid, what each key does |
| ThemeGridButtons.kt | All / Movies / TV Shows |
| ThemeCard.kt | one poster card in the grid |

Rules:

- Activities stay in `com.example.bluehive.themed`: the manifest and HomeSidebar name them there.
- Code both pages need goes in `shared/` or `data/`; `rows/` and `grid/` never import from each other.
- Every method here is held to the app's size budget (`checkMethodSizes`: 2,500 dex code units, 100 registers), checked after each release build.
