# Code style

## Formatting

### Opening brace layout

In Kotlin and Groovy, including Gradle scripts, keep each syntactic opening brace `{` on the same line as its preceding header or token. Start a new line immediately after the brace, including for empty blocks and lambdas. Braces inside literal values and string template delimiters follow the value's syntax.

### Logical blocks

Separate adjacent logical groups with exactly one blank line. A group can contain related declarations or several actions that complete one small step. Keep the lines of one group together.

### Parameters and arguments

Put each item on its own line when a constructor or function declaration has more than one parameter. Apply the same layout to argument lists with more than one item in constructor and function calls.

In Kotlin and Groovy, including Gradle scripts, keep the opening parenthesis on the same line as the function or constructor name. When the parameter or argument list spans multiple lines, start a new line immediately after `(`. Apply the newline rule to a single multiline parameter or argument as well.

```kotlin
send(
    recipient,
    message,
)
```

## Gradle DSL

### Gradle section configuration

Use full nested blocks when configuring Gradle sections. Expand dotted section blocks such as `kotlin.sourceSets` and `commonMain.dependencies` into their enclosing sections. Ordinary property and configuration lookups in build logic follow their API.

```groovy
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api project(":shared")
            }
        }
    }
}
```

## Kotlin declarations

### Class file layout

Put each independent class in its own `<ClassName>.kt` file. Keep a sealed class or sealed interface and its nested implementations together in one `<SealedType>.kt` file named after the sealed declaration.

### Packages and transport models

Apply the [feature package layout and request model lifetime](roles/feature-layout.md) to changed declarations and their usages.

### Closed sets

Represent each finite set of project-defined alternatives with a `sealed interface` and declare every variant inside it. Use the interface as the type of a property or parameter that selects a variant, including fields in application configuration models. Use nested `data object` declarations for stateless variants. `enum class` declarations are forbidden in project code, tests and templates.

### Model serialization

**Every project-defined type whose primary purpose is to represent data must be serializable.** This includes data classes, value classes, configuration models and sealed types that represent values such as an SMTP security mode. The requirement applies to internal, server-only and shared data. The serialization contract of a sealed data type must cover every variant.

Use `kotlinx.serialization` for Kotlin data types. Keep portable serialization contracts in the owning common module for all models that can participate in client-server exchange, including models intended for future exchange.

When a serializer uses a custom name for a `sealed interface` variant, declare that name with `@SerialName` on the variant. Use the same canonical name for serialization and deserialization.

### Control flow

Use `when` for chains of conditions, value matching and range or type checks. Use `if` or `if` with `else` for binary decisions. Replace `else if` chains with `when`.

```kotlin
when {
    loading -> showLoading()
    items.isEmpty() -> {
        showEmpty()
    }
    else -> showList(items)
}
```

### KDoc requirements

Every new `.kt` file must contain meaningful KDoc. Document each top-level or member class, interface, object, function and property. Write or update KDoc for affected declarations in existing files.

Explain the declaration's purpose and the behavior readers rely on, including applicable inputs, results, failures, side effects or concurrency constraints. Describe non-obvious internal invariants where they help the reader understand the implementation. Use `@param` for constructor arguments and `@return` for non-obvious results. Use `@property` or member KDoc for properties.

### Value-class property naming

Name the wrapped property of an inline value class after the backing Kotlin type in lower camel case. For example, use `val string: String`, `val long: Long` or `val int: Int`.

## Refactoring and evidence

After implementing the task and running its applicable behavior checks, make a separate refactoring pass over the changed code. Improve names, control flow and reuse where warranted. Preserve the working behavior, contracts and existing caller semantics. Rerun the applicable checks on the resulting code. Record the refactoring scope, any improvements and the observed checks before and after the pass in the task handoff.

## JavaScript Compose styles

### JS stylesheet rule

For a `jsMain` view with custom CSS, define `object <ViewName>Stylesheet : StyleSheet()` in the view's `ui/` package. Extend `org.jetbrains.compose.web.css.StyleSheet` and invoke `Style(<ViewName>Stylesheet)` in `onDraw()` before rendering DOM elements. Keep layout and other custom CSS in the stylesheet object.

## Design System Rule (web — Calm Studio)

The web client's design is the **Calm Studio** language. It is delivered as Kotlin, **never as a `.css`
file**. Five hard rules govern every web design change:

1. **Styles live in a Compose `StyleSheet`, not in CSS.** The single design stylesheet is
   `features/common/client/src/jsMain/kotlin/ui/CalmStudioStyleSheet.kt`
   (`object CalmStudioStyleSheet : StyleSheet(usePrefix = false)`). It self-registers in its `init` block
   with `StyleSheetsAggregator.addStyleSheet(this)`, and is force-loaded once at JS startup via
   `CalmStudioStyleSheet.ensureRegistered()` in `client/.../ClientJSPlugin.startPlugin`.
   - Each class is a **root-level `val name by style { }` delegate**. Because the sheet uses
     `usePrefix = false`, a delegate's property name **is** its emitted class name verbatim (`val btn` →
     `.btn`, `` val `content-inner` `` → `.content-inner`).
   - A class that is styled only *in context* (e.g. `.count` is styled by `.navitem .count`) still gets a
     root **token delegate with an empty body** (`val count by style {}`), declared **before** the
     components that use it, so it can be referenced typed from both the call site and the owning rule.
   - **Compound / state / descendant rules nest inside the base delegate** (the Style DSL "inheritance"):
     inside a `style { }` block `self` is the current selector, `className(count) style { }` is the
     descendant `self .count`, and `self + className(primary)` / `self + hover` build compound/pseudo
     selectors. Element children (`"svg"`, `"h3"`, …) stay raw — they are not classes.
   - Selectors that are **not a single class** — the `:root` `--cs-*` token block, the element reset,
     `::selection`, and the grouped input rule (built with `group(className(input), …)`) — stay raw in
     `init`.
   - **Do NOT create or ship `.css` files for the web client.** There is no `<link rel="stylesheet">`
     to a project stylesheet in `index.html` (only the Manrope web font remains).

2. **No raw class-name strings — reference `CalmStudioStyleSheet.<name>` everywhere.** Both at HTML call
   sites (`classes(CalmStudioStyleSheet.btn)`, never `classes("btn")`) and inside the stylesheet's nested
   rules (`className(count)`, `self + className(on)`).
   - Hyphenated names and the keyword `val` use backticks: `` CalmStudioStyleSheet.`content-inner` ``,
     `` CalmStudioStyleSheet.`reserved-flag` ``, `` CalmStudioStyleSheet.`val` ``.
   - **Exceptions that MUST stay raw strings:** `empty` and `right` — a `val empty` / `val right` clashes
     with the `SelectorsScope.empty` / `:right` members and the compiler demands an impossible `override`,
     so they stay `classes("empty")` / `classes("right")` and raw `".empty…"` / `".right"` rules. Dead
     Bootstrap utility classes still on a couple of avatar views (`rounded`, `rounded-circle`,
     `flex-shrink-0`) are not Calm Studio classes and keep their raw strings.

3. **Every design component is a `@Composable`.** Use the [tracked component library](../features/common/client/src/jsMain/kotlin/ui/components/)
   and [stylesheet](../features/common/client/src/jsMain/kotlin/ui/CalmStudioStyleSheet.kt)
   as the checked-in reference. Use the local `local.new_design/ui_kits/calm-studio/` reference when
   the operator supplies it for the task. Views compose screens from the shared components.

   - Existing components: buttons (`CalmButton`, `IconButton`), data display (`ItemCard`, `ItemRow`,
     `ListCard`, `NewListCard`, `PersonCard`, `CalmPill`, `PriorityPill`, `CardBadge`, `ReservedFlag`,
     and the `ItemGrid`/`RowsList`/`ListCardsGrid`/`PeopleGrid` containers), layout/nav (`ContentColumn`,
     `PageHead`, `Subline`, `Breadcrumb`, `Toolbar`, `SegmentedControl`), forms (`CalmForm`, `FieldSet`,
     `CalmTextField`, `CalmTextArea`, `FormRow`, `FormHint`, `PriorityOptions`), detail (`DetailLayout`,
     `DetailMedia`, `DetailField`, `PriceTag`, `LinkRow`, `ActionBar`), feedback (`EmptyState`,
     `CalmModal` + `ModalHeader`/`ModalBody`/`ModalFooter`/`ModalTabs`, `ConfirmModal`), toast
     (`ToastHost`/`Toaster`), and icons (`CalmIcon`/`CalmIcons`).
   - When the design gains or changes a component: add/update its `@Composable` here (mirroring the
     reference markup and class names) and the corresponding rules in `CalmStudioStyleSheet`.
   - Components take already-translated strings and primitive props / slots; they must not depend on
     feature domain types, so they stay reusable across every UI feature.

4. **Standard components everywhere possible — raw DOM / custom composables are the exception.** A view
   MUST compose from the standard Calm Studio `@Composable` components (rule 3) wherever one fits.
   Hand-written DOM with `classes(CalmStudioStyleSheet.<name>)`, or a new per-view/custom composable, is
   permitted **only** when the element needs customization an existing component cannot express, and the
   raw/custom code is then the minimum needed to achieve that result.
   - "Cannot express" means the component lacks the required capability or prop, e.g.: a real `<img>`
     where the component only renders a tint (`ItemCard`/`ItemRow`/`PersonCard` media), a custom non-string
     header (`PageHead` takes a `String` title), a number / read-only input (`CalmTextField` is
     string-only and always enabled-or-disabled), a native `.select`, or a control needing an extra
     positioning class `CalmButton`/etc. do not accept. App-shell chrome (`.sidebar`, `.topbar`, `.crumb`,
     `.navitem`, …) and pure layout utilities (`.formactions`, `.hstack`, `.sectionhead`) have no
     component and stay raw.
   - When you fall back to raw/custom, keep it local and say **why** (one line) so the exception is
     auditable. Do not hand-roll something a component already covers for convenience.

5. **Components MUST NOT be modified without a direct request to do so.** The shared composables in
   `features/common/client/src/jsMain/kotlin/ui/components/` (and their `CalmStudioStyleSheet` rules) are
   frozen unless the operator explicitly asks to change a component. If a view needs a capability a
   component lacks, do **not** edit the component to add it — either fall back to the raw/custom exception
   (rule 4) or stop and ask the operator to extend the component. Adding/altering a component's props,
   markup, or styling on your own initiative is the error.
