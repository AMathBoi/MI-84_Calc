# Source map

All client Kotlin paths below are relative to `src/client/kotlin/net/amathboi/mi84mod/client/`
unless a source set is given. Boundaries: [architecture](../ARCHITECTURE.md). Behavior: [button matrix](../BUTTON_MATRIX.md) and
[button reference](../BUTTON_REFERENCE.md);
[values](reference/values-and-tokens.md).

## Source files

| File | Purpose |
|---|---|
| `src/main/kotlin/.../Mi84_calc.kt` | Load logger |
| `Mi84_calcClient.kt` | Key mappings; gameplay H; attaches sidecar |
| `calculator/CalculatorKeyMappings.kt` | Rebindable N/H/K, shortcuts |
| `calculator/CalculatorKeyboardBridge.kt` | GLFW/KeyMapping bridge |
| `calculator/CalculatorScreen.kt` | Dedicated screen; Tab, Help/Settings |
| `calculator/CalculatorInventorySidecar.kt` | Badge, focus, carried stacks |
| `calculator/CalculatorChrome.kt` | Toolbar, tooltips, hint, badge |
| `calculator/CalculatorHelpScreen.kt`, `CalculatorHelpCards.kt` | Help tabs; card drawing |
| `calculator/CalculatorSettingsScreen.kt` | Settings tabs, preview, Key Binds |
| `calculator/CalculatorClip.kt` | Scissor stack for scaled rendering |
| `calculator/CalculatorUiPreferenceStore.kt` | UI preference file |
| `calculator/CalculatorWidget.kt` | Adapter: draw, focus, input |
| `calculator/CalculatorShellRenderer.kt` | Shell, tags, press |
| `calculator/LcdText.kt` | `LcdFace` Pixel/Clean metrics and bundled shell text faces |
| `calculator/CalculatorRenderer.kt` | Status strip, LCD, structured math, non-graph views |
| `calculator/CalculatorGraphRenderer.kt`, `GraphPen.kt` | Grid/axes, functions, plots, trace; lines |
| `CalculatorFunctionRenderer.kt`, `ui/YEqualsViewState.kt` | Y= row, look dialog |
| `TraceController.kt`, `TraceTableController.kt` | TRACE; table beside it |
| `ui/ScreenLayout.kt`, `ScreenSettingsMemory.kt`, `CalculatorTableGrid.kt` | Screen areas; Screen, Math Display; tables |
| `GraphCalculation.kt`, `ui/GraphCalcState.kt`, `GraphCalcController.kt` | CALC job, state, keys |
| `calculator/input/CalculatorKey.kt` | Typed identities of all 50 keys |
| `calculator/input/CalculatorKeyLayout.kt` | Hitboxes, LCD/status strip, drag area |
| `calculator/input/CalculatorCommand.kt` | Typed commands for all layers, placeholders |
| `calculator/input/CalculatorKeyboardInput.kt` | Keyboard adapter: mapping, repeats |
| `calculator/controller/CalculatorSession.kt` | Shared controller, sidecar state, inventory toggle |
| `calculator/controller/CalculatorController.kt` | Central dispatch, overlays, views |
| `calculator/controller/CalculatorViewControllers.kt` | Home, Y=, Window, TBLSET, FORMAT, Mode |
| `CalculatorMatrix.kt`, `CalculatorMatrixMemory.kt` | Matrix value, names; saved `[A]`–`[J]` |
| `CalculatorMatrixOperations.kt`, `CalculatorStoreCommands.kt` | Arithmetic; storing commands |
| `MatrixNotation.kt`, `ui/MatrixSizeState.kt` | Grid cells; F3 size |
| `MatrixEditorState.kt`, `MatrixEditorController.kt`, `CalculatorMatrixRenderer.kt` | Matrix editor and answer drawing |
| `ListEditorController.kt` | STAT→Edit keys and entry |
| `TableViewController.kt` | TABLE keys, cells |
| `StatPlotViewController.kt` | STAT PLOT keys |
| `calculator/ui/CalculatorTypography.kt` + `CalculatorKeyLegends.kt` | Pixel/Clean selection; shell legends |
| `calculator/ui/CalculatorColorway.kt` | Colorways and `LcdPlotInk` |
| `ui/ListAnswerLines.kt`, `ui/FieldRows.kt` | Rows of a list answer; visible Y=/WINDOW rows |
| `ui/ModeRowLayout.kt` | Mode row wrapping and scrolling |
| `calculator/ui/CalculatorPresentationLayout.kt` | Fit, scale, drag |
| `calculator/ui/CalculatorUiPreferences.kt` | UI preferences, v1 codec |
| `calculator/ui/CalculatorFocusNavigation.kt` | Focus |
| `calculator/ui/CalculatorKeyHints.kt`, `CalculatorHelpContent.kt` | Key hints; Help |
| `calculator/ui/CalculatorNarration.kt` | Widget/badge/toolbar narration |
| `calculator/ui/PointerReleaseOwnership.kt` | Release ownership |
| `calculator/ui/CalculatorUiState.kt`, `HomeErrorState.kt` | View, errors, modifiers, menus, trace/zoom |
| `calculator/ui/CalculatorCatalog.kt`, `CatalogState.kt` | CATALOG rows/help text; selection, origin rules |
| `calculator/controller/CatalogController.kt`, `calculator/CalculatorCatalogRenderer.kt` | CATALOG open/close/keys; drawing |
| `CalculatorRecall.kt`, `RecallState.kt`, `RecallController.kt`, `CalculatorRecallRenderer.kt` | RCL sources, state, keys, drawing |
| `calculator/ui/TableViewState.kt`, `StatPlotViewState.kt` | TABLE; STAT PLOT tab |
| `calculator/ui/CompactMenuState.kt` | Compact menus, tabs, items |
| `calculator/ui/FunctionMenuState.kt` | Bottom-tab F1–F4 overlays, origins, fraction fields |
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
| `CalculatorDisplayMemory.kt` | Home input/history, Ans, applying outcomes |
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
| `Mi84_calcDataGenerator.kt` | - |
| `assets/mi84_calc/textures/calculator/block_classic*.png` | Shells |
| `assets/mi84_calc/font/lcd_*.json`, `textures/font/*.png` | LCD fonts |
| `scripts/generate_block_classic_assets.py` | Shells, LCD fonts |
| `scripts/build_clean_fonts.py` | Clean fonts |
| `src/client/java/.../mixin/client/CreativeModeInventoryScreenMixin.java` | Creative characters to focused sidecar |
| `src/main/java/.../ExampleMixin.java` | Unused |

Clean font provenance, regeneration and notices: [typography](typography.md).
