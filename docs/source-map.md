# Source map

Kotlin paths below are under `src/main/kotlin/net/amathboi/mi84mod/client/` (`core/`, or `mod/` if marked M). Tests: `core/src/test`. See [architecture](../ARCHITECTURE.md), [modules](targets.md), [keys](../BUTTON_MATRIX.md), [values](reference/values-and-tokens.md).

## Source files

| File | Purpose |
|---|---|
| `Mi84Client.kt` | M: start; H; attaches sidecar |
| `platform/ClientHooks.kt`, `platform/<loader>/` | M: loader events, entrypoint |
| `platform/Platform.kt` | Config directory, loaded mods |
| `CalculatorKeyMappings.kt` | M: rebindable N/H/K, shortcuts |
| `CalculatorKeyboardBridge.kt`, `GameKeys.kt` | M: key/modifier bridge |
| `GameTypes.kt`, `Minecraft26.kt` | M: versioned Screen/Widget shims |
| `CalculatorScreen.kt` | M: dedicated screen |
| `CalculatorInventorySidecar.kt`, `InventoryReturn.kt` | M: sidecar input |
| `ui/SidecarInput.kt`, `ui/SidecarSpace.kt` | Press/key rules; AUTO |
| `InventorySpaceReader.kt` | M: free space |
| `ui/InventoryArrangement.kt` | Badge, sidecar |
| `CalculatorScreenAreas.kt` | M: own areas |
| `InventoryControls.kt` (M), `ui/ModControls.kt` | [Mod buttons](reference/inventory-mods.md) |
| `compat/` | M: [viewers](reference/item-viewers.md), adapters (pure parts in core) |
| `CalculatorChrome.kt` | Toolbar, icons |
| `CalculatorBadge.kt`, `CalculatorFeedback.kt` | M: badge, tooltips, click |
| `CalculatorHelpScreen.kt` (M), `CalculatorHelpCards.kt` | Help tabs, cards |
| `CalculatorSettingsScreen.kt` | M: tabs, preview, Key Binds |
| `LcdCanvas.kt` | Drawing interfaces |
| `MinecraftCanvas.kt`, `CalculatorClip.kt`, `PixelClip.kt`, `Clipped26.kt` | M: graphics, pixel scissors |
| `CalculatorUiPreferenceStore.kt` | UI preference file |
| `CalculatorWidget.kt` | M: draw, focus, input |
| `CalculatorShellRenderer.kt` | Shell, tags |
| `LcdText.kt` | `LcdFace` metrics, shell text faces |
| `CalculatorRenderer.kt` | Status strip, LCD, non-graph views |
| `CalculatorGraphRenderer.kt`, `GraphPen.kt` | Grid/axes, functions, plots, trace; lines |
| `CalculatorFunctionRenderer.kt`, `ui/YEqualsViewState.kt` | Y= row, look dialog |
| `TraceController.kt`, `TraceTableController.kt` | TRACE; table beside it |
| `ui/ScreenLayout.kt`, `ScreenSettingsMemory.kt`, `CalculatorTableGrid.kt` | Screen areas; Screen, Math Display; tables |
| `GraphCalculation.kt`, `ui/GraphCalcState.kt`, `GraphCalcController.kt` | CALC job, state, keys |
| `input/CalculatorKey.kt` | The 50 keys |
| `input/CalculatorKeyLayout.kt` | Hitboxes, LCD/status strip, drag area |
| `input/CalculatorCommand.kt` | Typed commands |
| `input/CalculatorKeyboardInput.kt` | Keyboard mapping, repeats |
| `controller/CalculatorSession.kt` | Shared state |
| `controller/CalculatorController.kt` | Dispatch, overlays |
| `controller/CalculatorViewControllers.kt` | Other views |
| `CalculatorMatrix.kt`, `CalculatorMatrixMemory.kt` | Matrix value, names; saved `[A]`–`[J]` |
| `CalculatorMatrixOperations.kt`, `CalculatorStoreCommands.kt` | Matrix ops, stores |
| `MatrixNotation.kt`, `ui/MatrixSizeState.kt` | Grid cells, F3 size |
| `MatrixEditorState.kt`, `MatrixEditorController.kt`, `CalculatorMatrixRenderer.kt` | Matrix editor/draw |
| `ListEditorController.kt` | STAT→Edit |
| `TableViewController.kt`, `StatPlotViewController.kt` | TABLE, STAT PLOT keys |
| `ui/CalculatorTypography.kt`, `CalculatorKeyLegends.kt` | Pixel/Clean, legends |
| `ui/CalculatorColorway.kt` | Colorways, `LcdPlotInk` |
| `ui/ListAnswerLines.kt`, `ui/FieldRows.kt` | List rows, Y=/WINDOW rows |
| `ui/ModeRowLayout.kt` | Mode row layout |
| `ui/CalculatorPresentationLayout.kt`, `ui/CalculatorUiPreferences.kt` | Fit/drag; UI prefs v1 |
| `ui/CalculatorFocusNavigation.kt`, `ui/CalculatorNarration.kt` | Focus; narration |
| `ui/CalculatorKeyHints.kt`, `CalculatorHelpContent.kt` | Key hints; Help |
| `ui/PointerReleaseOwnership.kt` | Release ownership |
| `ui/CalculatorUiState.kt`, `HomeErrorState.kt` | View, errors, modifiers, menus |
| `ui/CalculatorCatalog.kt`, `CatalogState.kt` | CATALOG rows; selection |
| `controller/CatalogController.kt`, `CalculatorCatalogRenderer.kt` | CATALOG keys; drawing |
| `CalculatorRecall.kt`, `RecallState.kt`, `RecallController.kt`, `CalculatorRecallRenderer.kt` | RCL sources, state, keys, drawing |
| `ui/TableViewState.kt`, `StatPlotViewState.kt` | TABLE; STAT PLOT tab |
| `ui/CompactMenuState.kt` | Compact menus, tabs, items |
| `ui/FunctionMenuState.kt` | Bottom-tab F1–F4 overlays, origins, fraction fields |
| `ExpressionEditingTokens.kt`, `LineEditor.kt`, `PowerNotation.kt`, `NegativeSign.kt` | Editing, exponents, drawn sign |
| `MathDisplayTokens.kt`, `ClassicNotation.kt` | Structured, one-line display |
| `TemplateNotation.kt`, `ui/BoxTemplateState.kt` | Shared text, capacity, boxes |
| `EntryNotice.kt`, `EntryRoom.kt`, `LinePan.kt` | Refusals, room, pan |
| `Piecewise`/`CalculusNotation.kt`, `CalculusSigns.kt`, `ui/…TemplateState.kt` | Per template |
| `CalculatorNumberFormat.kt`, `CalculatorFractionDisplay.kt`, `DmsNotation.kt` | Number, fraction, DMS text |
| `CalculatorValue.kt` | Typed values, outcomes, errors, locations |
| `CalculatorTokens.kt` | Token registry |
| `CalculatorExpressionEvaluator.kt` | Shared evaluation path and store environment |
| `ScalarExpressionParser.kt`, `ExactFractionParser.kt`, `BracketCompletion.kt` | Parsers |
| `RealFunctionEvaluator.kt`, `RealScalarFunctions.kt`, `ComplexScalarFunctions.kt` | Real rules, counting/!/hyperbolic, complex rules |
| `NumericalMethods.kt`, `ExtremumAndRootMethods.kt`, `ScalarScope.kt` | nDeriv/fnInt/Σ; extrema/roots; bound variables |
| `SolverController.kt`, `SolverState.kt`, `SolverMemory.kt`, `SolverCalculation.kt`, `ExpressionField.kt` | Solver keys, state, storage, job; line editor |
| `HomeCalculation.kt`, `CalculationSnapshot.kt`, `CalculationWork.kt` | Entry, inputs, work limit |
| `CalculationThreads.kt`, `CalculatorSamples.kt`, `CalculationController.kt` | Background values; submit/stop |
| `CalculatorDisplayMemory.kt` | Home input/history, Ans, outcomes |
| `CalculatorVariableMemory.kt` | Saved A-Z/θ; legacy X import |
| `CalculatorListMemory.kt`, `CalculatorListOperations.kt` | Lists, codec; operations |
| `CalculatorRandom.kt`, `CalculatorRandomMemory.kt` | Random; state |
| `CalculatorStatistics.kt`, `CalculatorStatisticsMemory.kt` | Statistics; saved |
| `Calculator`/`IterativeRegressions.kt`, `LeastSquaresSearch.kt` | Fits; Logistic/SinReg |
| `StatisticsController.kt`, `StatisticsFormState.kt`, `CalculatorStatisticsRenderer.kt` | STAT form/results |
| `ProbabilityDistributions.kt`, `IncompleteFunctions.kt` | DISTR values |
| `DistributionController`/`FormState.kt`; `WizardForm.kt` | Form |
| `CalculatorDrawings.kt`, `DrawingController.kt` | Shades, regions |
| `CalculatorPersistence.kt` | Atomic file saves |
| `ModeSettingsMemory.kt` | Saved Mode options |
| `YEqualsMemory.kt`, `FunctionSettings.kt` | Saved equations, On/Off, look; who is used |
| `GraphType.kt`, `ParameterRange.kt` | Graph types, file; T/θ range |
| `GraphPath.kt`, `GraphCurves.kt`, `PolarCoordinates.kt` | Points, curves; R, θ |
| `WindowSettingsMemory.kt` | Saved WINDOW settings, cursors |
| `TableSettingsMemory.kt` | Saved TblStart/ΔTbl, Auto/Ask |
| `FormatSettingsMemory.kt`, `StatPlotSettingsMemory.kt` | Saved FORMAT; plots |
| `StatPlotGraphData.kt` | Pairing, clipping |
| `ZoomMemory.kt`, `GraphNavigationMath.kt` | Zoom memory/factor; trace clamping, bounds, continuity |
| `mod/src/main/resources/assets/mi84_calc/textures/calculator/block_classic*.png` | Shells |
| `…/font/lcd_*.json`, `textures/font/*.png` | LCD fonts |
| `scripts/generate_block_classic_assets.py` | Shells, LCD fonts |
| `scripts/build_clean_fonts.py` | Clean fonts |
| `mod/src/main/java/.../mixin/client/` | Sidecar input; container bounds; 1.21.11 clip |
| `mod/versions/<target>/`, `mod/build.*.gradle.kts` | Per-target properties, loader builds, `compat-mods.json` |
| `gradle/mod-common.gradle.kts`, `compat-profiles*.gradle.kts`, `ttf-1.20.1.gradle.kts` | Shared build; test mods; 1.20.1 clean fonts |

Clean font notices: [typography](typography.md).
