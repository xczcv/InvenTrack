package kursach.view;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;
import kursach.controller.MainController;
import kursach.model.Asset;
import kursach.model.AssetAvailabilityReport;
import kursach.model.AssetFilter;
import kursach.model.AssetHistory;
import kursach.model.AssetStatus;
import kursach.model.AssetValuePeriodReport;
import kursach.model.Category;
import kursach.model.CategoryNode;
import kursach.model.Location;
import kursach.model.ResponsiblePerson;
import kursach.service.AssetService;
import kursach.service.CategoryService;
import kursach.service.CsvExportService;
import kursach.service.DashboardService;
import kursach.service.LocationService;
import kursach.service.ReportService;
import kursach.service.ResponsiblePersonService;
import kursach.service.ValidationException;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public class MainView {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final MainController controller = new MainController();
    private final AssetService assetService = new AssetService();
    private final CategoryService categoryService = new CategoryService();
    private final LocationService locationService = new LocationService();
    private final ResponsiblePersonService responsiblePersonService = new ResponsiblePersonService();
    private final ReportService reportService = new ReportService();
    private final CsvExportService csvExportService = new CsvExportService();
    private final DashboardService dashboardService = new DashboardService();

    private final List<Button> navigationButtons = new ArrayList<>();
    private final Map<String, Label> metricValueLabels = new HashMap<>();
    private final Map<Long, Category> categoriesById = new HashMap<>();
    private final Map<Long, Location> locationsById = new HashMap<>();
    private final Map<Long, ResponsiblePerson> personsById = new HashMap<>();
    private final Map<Long, Asset> assetsById = new HashMap<>();

    private final Label footerStatusLabel = new Label("");
    private final StackPane contentHolder = new StackPane();
    private final Map<String, Node> sections = new HashMap<>();

    private TableView<Asset> assetTable;
    private TextField assetSearchField;
    private ComboBox<Category> assetCategoryFilter;
    private ComboBox<Location> assetLocationFilter;
    private ComboBox<ResponsiblePerson> assetResponsibleFilter;
    private ComboBox<AssetStatus> assetStatusFilter;
    private TextField assetMinPriceField;
    private TextField assetMaxPriceField;
    private DatePicker assetDateFromPicker;
    private DatePicker assetDateToPicker;

    private TreeTableView<Category> categoryTreeTable;
    private TableView<Location> locationTable;
    private TableView<ResponsiblePerson> responsiblePersonTable;
    private TableView<HistoryRow> historyTable;
    private ComboBox<Asset> historyAssetFilter;
    private TextField historySearchField;

    private Label reportTotalAssetsLabel;
    private Label reportTotalValueLabel;
    private Label reportAssetCountLabel;
    private DatePicker reportDateFromPicker;
    private DatePicker reportDateToPicker;
    private TableView<CountRow> categoryCountTable;
    private TableView<CountRow> statusCountTable;
    private TableView<CountRow> locationCountTable;
    private TableView<ValueRow> valueByCategoryTable;

    private List<Category> categories = new ArrayList<>();
    private List<Location> locations = new ArrayList<>();
    private List<ResponsiblePerson> responsiblePersons = new ArrayList<>();
    private List<Asset> assets = new ArrayList<>();
    private List<AssetHistory> historyEntries = new ArrayList<>();

    public Parent build() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        contentHolder.getStyleClass().add("content-holder");
        contentHolder.setPadding(new Insets(24));

        createSections();
        sections.forEach(controller::registerSection);

        root.setTop(createHeader());
        root.setLeft(createSidebar());
        root.setCenter(contentHolder);
        root.setBottom(createFooter());

        refreshAllData();
        showSection("Майно");
        return root;
    }

    private void createSections() {
        sections.put("Майно", createAssetSection());
        sections.put("Категорії", createCategorySection());
        sections.put("Приміщення", createLocationSection());
        sections.put("Відповідальні особи", createResponsiblePersonSection());
        sections.put("Історія змін", createHistorySection());
        sections.put("Звітність", createReportSection());
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(24, 18, 24, 18));
        sidebar.setPrefWidth(250);

        Label menuTitle = new Label("Розділи");
        menuTitle.getStyleClass().add("menu-title");
        sidebar.getChildren().add(menuTitle);

        for (String sectionName : List.of("Майно", "Категорії", "Приміщення", "Відповідальні особи", "Історія змін", "Звітність")) {
            Button button = new Button(sectionName);
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> showSection(sectionName));
            navigationButtons.add(button);
            sidebar.getChildren().add(button);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().addAll(spacer, new Separator(), createMetricsCard());
        return sidebar;
    }

    private VBox createMetricsCard() {
        VBox card = new VBox(10);
        card.getStyleClass().add("metrics-card");

        Label title = new Label("Огляд бази");
        title.getStyleClass().add("card-title");
        card.getChildren().add(title);

        for (String key : List.of("Майно в базі", "Категорії", "Приміщення", "Відповідальні особи")) {
            HBox row = new HBox();
            row.setAlignment(Pos.CENTER_LEFT);

            Label nameLabel = new Label(key);
            nameLabel.getStyleClass().add("metric-name");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label valueLabel = new Label("0");
            valueLabel.getStyleClass().add("metric-value");
            metricValueLabels.put(key, valueLabel);

            row.getChildren().addAll(nameLabel, spacer, valueLabel);
            card.getChildren().add(row);
        }
        return card;
    }

    private Node createAssetSection() {
        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("section-shell");

        VBox topContainer = new VBox(16);
        topContainer.getChildren().add(createSectionHeader(
                "Майно",
                "Реєстр майна з пошуком, фільтрацією, карткою об'єкта та операціями стану."
        ));

        topContainer.getChildren().add(createAssetFilterCard());
        topContainer.getChildren().add(createAssetActionBar());
        pane.setTop(topContainer);

        assetTable = new TableView<>();
        assetTable.getStyleClass().add("data-table");
        assetTable.setPlaceholder(createPlaceholderLabel());
        assetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Asset, String> inventoryColumn = new TableColumn<>("Інвентарний номер");
        inventoryColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getInventoryNumber()));

        TableColumn<Asset, String> nameColumn = new TableColumn<>("Назва");
        nameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getName()));

        TableColumn<Asset, String> categoryColumn = new TableColumn<>("Категорія");
        categoryColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(getCategoryName(data.getValue().getCategoryId())));

        TableColumn<Asset, BigDecimal> priceColumn = new TableColumn<>("Вартість");
        priceColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getPrice()));
        priceColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toPlainString());
            }
        });

        TableColumn<Asset, LocalDate> purchaseDateColumn = new TableColumn<>("Дата придбання");
        purchaseDateColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getPurchaseDate()));
        purchaseDateColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });

        TableColumn<Asset, String> locationColumn = new TableColumn<>("Приміщення");
        locationColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(getLocationName(data.getValue().getLocationId())));

        TableColumn<Asset, String> responsibleColumn = new TableColumn<>("Відповідальна особа");
        responsibleColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(getResponsiblePersonName(data.getValue().getResponsiblePersonId())));

        TableColumn<Asset, AssetStatus> statusColumn = new TableColumn<>("Стан");
        statusColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getStatus()));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(AssetStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item.getDisplayName());
                badge.getStyleClass().addAll("status-badge", "status-" + item.name().toLowerCase());
                setGraphic(badge);
            }
        });

        assetTable.getColumns().addAll(
                inventoryColumn, nameColumn, categoryColumn, priceColumn,
                purchaseDateColumn, locationColumn, responsibleColumn, statusColumn
        );
        assetTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && assetTable.getSelectionModel().getSelectedItem() != null) {
                showAssetCardDialog(assetTable.getSelectionModel().getSelectedItem());
            }
        });

        pane.setCenter(assetTable);
        BorderPane.setMargin(assetTable, new Insets(18, 0, 0, 0));
        return pane;
    }

    private Node createCategorySection() {
        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("section-shell");

        VBox topContainer = new VBox(16);
        topContainer.getChildren().add(createSectionHeader(
                "Категорії",
                "Ієрархія категорій для групування різних типів майна."
        ));
        topContainer.getChildren().add(createCategoryActionBar());
        pane.setTop(topContainer);

        categoryTreeTable = new TreeTableView<>();
        categoryTreeTable.getStyleClass().add("data-table");
        categoryTreeTable.setPlaceholder(createPlaceholderLabel());
        categoryTreeTable.setShowRoot(false);
        categoryTreeTable.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TreeTableColumn<Category, String> nameColumn = new TreeTableColumn<>("Назва");
        nameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getValue().getName()));

        TreeTableColumn<Category, String> parentColumn = new TreeTableColumn<>("Батьківська категорія");
        parentColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(getCategoryName(data.getValue().getValue().getParentId())));

        TreeTableColumn<Category, String> descriptionColumn = new TreeTableColumn<>("Опис");
        descriptionColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getValue().getDescription()));

        categoryTreeTable.getColumns().addAll(nameColumn, parentColumn, descriptionColumn);
        pane.setCenter(categoryTreeTable);
        BorderPane.setMargin(categoryTreeTable, new Insets(18, 0, 0, 0));
        return pane;
    }

    private Node createLocationSection() {
        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("section-shell");

        VBox topContainer = new VBox(16);
        topContainer.getChildren().add(createSectionHeader(
                "Приміщення",
                "Довідник місць розташування майна в межах установи."
        ));
        topContainer.getChildren().add(createLocationActionBar());
        pane.setTop(topContainer);

        locationTable = new TableView<>();
        locationTable.getStyleClass().add("data-table");
        locationTable.setPlaceholder(createPlaceholderLabel());
        locationTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        locationTable.getColumns().addAll(
                createTextColumn("Назва", Location::getName),
                createTextColumn("Корпус", Location::getBuilding),
                createTextColumn("Номер приміщення", Location::getRoomNumber),
                createTextColumn("Опис", Location::getDescription)
        );

        pane.setCenter(locationTable);
        BorderPane.setMargin(locationTable, new Insets(18, 0, 0, 0));
        return pane;
    }

    private Node createResponsiblePersonSection() {
        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("section-shell");

        VBox topContainer = new VBox(16);
        topContainer.getChildren().add(createSectionHeader(
                "Відповідальні особи",
                "Перелік працівників, за якими закріплено майно."
        ));
        topContainer.getChildren().add(createResponsibleActionBar());
        pane.setTop(topContainer);

        responsiblePersonTable = new TableView<>();
        responsiblePersonTable.getStyleClass().add("data-table");
        responsiblePersonTable.setPlaceholder(createPlaceholderLabel());
        responsiblePersonTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        responsiblePersonTable.getColumns().addAll(
                createTextColumn("ПІБ", ResponsiblePerson::getFullName),
                createTextColumn("Посада", ResponsiblePerson::getPosition),
                createTextColumn("Підрозділ", ResponsiblePerson::getDepartment),
                createTextColumn("Телефон", ResponsiblePerson::getPhone),
                createTextColumn("Email", ResponsiblePerson::getEmail)
        );

        pane.setCenter(responsiblePersonTable);
        BorderPane.setMargin(responsiblePersonTable, new Insets(18, 0, 0, 0));
        return pane;
    }

    private Node createHistorySection() {
        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("section-shell");

        VBox topContainer = new VBox(16);
        topContainer.getChildren().add(createSectionHeader(
                "Історія змін",
                "Журнал операцій з майном із пошуком за об'єктом та текстом."
        ));
        topContainer.getChildren().add(createHistoryFilterCard());
        pane.setTop(topContainer);

        historyTable = new TableView<>();
        historyTable.getStyleClass().add("data-table");
        historyTable.setPlaceholder(createPlaceholderLabel());
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        historyTable.getColumns().addAll(
                createTextColumn("Дата", HistoryRow::formattedDate),
                createTextColumn("Інвентарний номер", HistoryRow::inventoryNumber),
                createTextColumn("Назва майна", HistoryRow::assetName),
                createTextColumn("Операція", HistoryRow::operationLabel),
                createTextColumn("Поле", HistoryRow::fieldLabel),
                createTextColumn("Попереднє значення", HistoryRow::oldValue),
                createTextColumn("Нове значення", HistoryRow::newValue),
                createTextColumn("Примітка", HistoryRow::note)
        );

        pane.setCenter(historyTable);
        BorderPane.setMargin(historyTable, new Insets(18, 0, 0, 0));
        return pane;
    }

    private Node createReportSection() {
        VBox container = new VBox(18);
        container.getStyleClass().add("section-shell");
        container.getChildren().add(createSectionHeader(
                "Звітність",
                "Аналітичні дані про наявність майна та його вартість за період."
        ));

        VBox availabilityCard = new VBox(16);
        availabilityCard.getStyleClass().add("section-card");

        HBox availabilityHeader = new HBox(12);
        availabilityHeader.setAlignment(Pos.CENTER_LEFT);
        Label availabilityTitle = new Label("Наявність майна");
        availabilityTitle.getStyleClass().add("card-title");
        Button exportAvailabilityButton = createActionButton("Експорт CSV");
        exportAvailabilityButton.setOnAction(event -> exportAvailabilityReport());
        availabilityHeader.getChildren().addAll(availabilityTitle, spacer(), exportAvailabilityButton);

        HBox totalRow = new HBox(12);
        totalRow.getStyleClass().add("report-summary-row");
        Label totalCaption = new Label("Загальна кількість");
        totalCaption.getStyleClass().add("metric-name");
        reportTotalAssetsLabel = new Label("0");
        reportTotalAssetsLabel.getStyleClass().add("metric-value");
        totalRow.getChildren().addAll(totalCaption, spacer(), reportTotalAssetsLabel);

        SplitPane availabilityTables = new SplitPane();
        availabilityTables.setDividerPositions(0.33, 0.66);
        categoryCountTable = createCountTable("Кількість за категоріями");
        statusCountTable = createCountTable("Кількість за станами");
        locationCountTable = createCountTable("Кількість за приміщеннями");
        availabilityTables.getItems().addAll(wrapTitledTable("Категорії", categoryCountTable),
                wrapTitledTable("Стани", statusCountTable),
                wrapTitledTable("Приміщення", locationCountTable));

        availabilityCard.getChildren().addAll(availabilityHeader, totalRow, availabilityTables);

        VBox valueCard = new VBox(16);
        valueCard.getStyleClass().add("section-card");

        HBox valueHeader = new HBox(12);
        valueHeader.setAlignment(Pos.CENTER_LEFT);
        Label valueTitle = new Label("Вартість майна за період");
        valueTitle.getStyleClass().add("card-title");
        Button formReportButton = createPrimaryButton("Формування звіту");
        formReportButton.setOnAction(event -> refreshReports());
        Button exportValueButton = createActionButton("Експорт CSV");
        exportValueButton.setOnAction(event -> exportValueReport());
        valueHeader.getChildren().addAll(valueTitle, spacer(), formReportButton, exportValueButton);

        GridPane valueFilters = createFormGrid();
        reportDateFromPicker = new DatePicker();
        reportDateToPicker = new DatePicker();
        reportDateFromPicker.getStyleClass().add("input-field");
        reportDateToPicker.getStyleClass().add("input-field");
        addField(valueFilters, 0, "Дата від", reportDateFromPicker);
        addField(valueFilters, 1, "Дата до", reportDateToPicker);

        HBox valueSummary = new HBox(18);
        valueSummary.getChildren().addAll(
                createSummaryCard("Загальна вартість", reportTotalValueLabel = createMetricLabel()),
                createSummaryCard("Кількість одиниць", reportAssetCountLabel = createMetricLabel())
        );

        valueByCategoryTable = new TableView<>();
        valueByCategoryTable.getStyleClass().add("data-table");
        valueByCategoryTable.setPlaceholder(createPlaceholderLabel());
        valueByCategoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        valueByCategoryTable.getColumns().addAll(
                createTextColumn("Категорія", ValueRow::categoryName),
                createTextColumn("Кількість", valueRow -> String.valueOf(valueRow.assetCount())),
                createTextColumn("Вартість", valueRow -> valueRow.totalValue().toPlainString())
        );

        valueCard.getChildren().addAll(valueHeader, valueFilters, valueSummary, valueByCategoryTable);

        container.getChildren().addAll(availabilityCard, valueCard);

        ScrollPane scrollPane = new ScrollPane(container);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: transparent;");
        return scrollPane;
    }

    private VBox createAssetFilterCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("section-card");

        Label title = new Label("Пошук і фільтрація");
        title.getStyleClass().add("card-title");

        GridPane grid = createFormGrid();

        assetSearchField = new TextField();
        assetCategoryFilter = new ComboBox<>();
        assetLocationFilter = new ComboBox<>();
        assetResponsibleFilter = new ComboBox<>();
        assetStatusFilter = new ComboBox<>();
        assetMinPriceField = new TextField();
        assetMaxPriceField = new TextField();
        assetDateFromPicker = new DatePicker();
        assetDateToPicker = new DatePicker();

        styleInputs(assetSearchField, assetCategoryFilter, assetLocationFilter, assetResponsibleFilter,
                assetStatusFilter, assetMinPriceField, assetMaxPriceField, assetDateFromPicker, assetDateToPicker);

        assetSearchField.setPromptText("Назва або інвентарний номер");
        assetCategoryFilter.setPromptText("Категорія");
        assetLocationFilter.setPromptText("Приміщення");
        assetResponsibleFilter.setPromptText("Відповідальна особа");
        assetStatusFilter.setPromptText("Стан");
        assetStatusFilter.setItems(FXCollections.observableArrayList(AssetStatus.values()));
        assetStatusFilter.setConverter(createAssetStatusConverter());

        configureCategoryCombo(assetCategoryFilter);
        configureLocationCombo(assetLocationFilter);
        configureResponsibleCombo(assetResponsibleFilter);

        addField(grid, 0, "Текст пошуку", assetSearchField);
        addField(grid, 1, "Категорія", assetCategoryFilter);
        addField(grid, 2, "Приміщення", assetLocationFilter);
        addField(grid, 3, "Відповідальна особа", assetResponsibleFilter);
        addField(grid, 4, "Стан", assetStatusFilter);
        addField(grid, 5, "Мінімальна вартість", assetMinPriceField);
        addField(grid, 6, "Максимальна вартість", assetMaxPriceField);
        addField(grid, 7, "Дата придбання від", assetDateFromPicker);
        addField(grid, 8, "Дата придбання до", assetDateToPicker);

        HBox buttons = new HBox(12);
        Button filterButton = createPrimaryButton("Фільтрація");
        filterButton.setOnAction(event -> applyAssetFilters());
        Button clearButton = createActionButton("Очищення фільтрів");
        clearButton.setOnAction(event -> clearAssetFilters());
        buttons.getChildren().addAll(filterButton, clearButton);

        card.getChildren().addAll(title, grid, buttons);
        return card;
    }

    private HBox createAssetActionBar() {
        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button addButton = createPrimaryButton("Додавання майна");
        addButton.setOnAction(event -> showAssetDialog(null));

        Button editButton = createActionButton("Редагування");
        editButton.setOnAction(event -> {
            Asset selectedAsset = getSelectedAsset();
            if (selectedAsset != null) {
                showAssetDialog(selectedAsset);
            }
        });

        Button cardButton = createActionButton("Картка майна");
        cardButton.setOnAction(event -> {
            Asset selectedAsset = getSelectedAsset();
            if (selectedAsset != null) {
                showAssetCardDialog(selectedAsset);
            }
        });

        Button writeOffButton = createActionButton("Списання");
        writeOffButton.setOnAction(event -> {
            Asset selectedAsset = getSelectedAsset();
            if (selectedAsset != null) {
                handleWriteOff(selectedAsset);
            }
        });

        Button deleteButton = createActionButton("Видалення");
        deleteButton.setOnAction(event -> {
            Asset selectedAsset = getSelectedAsset();
            if (selectedAsset != null) {
                handleDeleteAsset(selectedAsset);
            }
        });

        Button exportButton = createActionButton("Експорт CSV");
        exportButton.setOnAction(event -> exportAssetsToCsv());

        actions.getChildren().addAll(addButton, editButton, cardButton, writeOffButton, deleteButton, exportButton);
        return actions;
    }

    private HBox createCategoryActionBar() {
        HBox actions = new HBox(12);
        Button addButton = createPrimaryButton("Додавання категорії");
        addButton.setOnAction(event -> showCategoryDialog(null));
        Button editButton = createActionButton("Редагування");
        editButton.setOnAction(event -> {
            Category selectedCategory = getSelectedCategory();
            if (selectedCategory != null) {
                showCategoryDialog(selectedCategory);
            }
        });
        Button deleteButton = createActionButton("Видалення");
        deleteButton.setOnAction(event -> {
            Category selectedCategory = getSelectedCategory();
            if (selectedCategory != null && confirmAction("Видалення категорії", "Поточна категорія буде видалена.")) {
                executeAction(() -> {
                    categoryService.deleteById(selectedCategory.getId());
                    refreshAllData();
                    setFooterStatus("Категорію видалено");
                });
            }
        });
        actions.getChildren().addAll(addButton, editButton, deleteButton);
        return actions;
    }

    private HBox createLocationActionBar() {
        HBox actions = new HBox(12);
        Button addButton = createPrimaryButton("Додавання приміщення");
        addButton.setOnAction(event -> showLocationDialog(null));
        Button editButton = createActionButton("Редагування");
        editButton.setOnAction(event -> {
            Location selectedLocation = locationTable.getSelectionModel().getSelectedItem();
            if (selectedLocation != null) {
                showLocationDialog(selectedLocation);
            }
        });
        Button deleteButton = createActionButton("Видалення");
        deleteButton.setOnAction(event -> {
            Location selectedLocation = locationTable.getSelectionModel().getSelectedItem();
            if (selectedLocation != null && confirmAction("Видалення приміщення", "Поточне приміщення буде видалено.")) {
                executeAction(() -> {
                    locationService.deleteById(selectedLocation.getId());
                    refreshAllData();
                    setFooterStatus("Приміщення видалено");
                });
            }
        });
        actions.getChildren().addAll(addButton, editButton, deleteButton);
        return actions;
    }

    private HBox createResponsibleActionBar() {
        HBox actions = new HBox(12);
        Button addButton = createPrimaryButton("Додавання особи");
        addButton.setOnAction(event -> showResponsiblePersonDialog(null));
        Button editButton = createActionButton("Редагування");
        editButton.setOnAction(event -> {
            ResponsiblePerson selectedPerson = responsiblePersonTable.getSelectionModel().getSelectedItem();
            if (selectedPerson != null) {
                showResponsiblePersonDialog(selectedPerson);
            }
        });
        Button deleteButton = createActionButton("Видалення");
        deleteButton.setOnAction(event -> {
            ResponsiblePerson selectedPerson = responsiblePersonTable.getSelectionModel().getSelectedItem();
            if (selectedPerson != null && confirmAction("Видалення відповідальної особи", "Поточний запис буде видалено.")) {
                executeAction(() -> {
                    responsiblePersonService.deleteById(selectedPerson.getId());
                    refreshAllData();
                    setFooterStatus("Відповідальну особу видалено");
                });
            }
        });
        actions.getChildren().addAll(addButton, editButton, deleteButton);
        return actions;
    }

    private VBox createHistoryFilterCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("section-card");

        Label title = new Label("Параметри відбору");
        title.getStyleClass().add("card-title");

        GridPane grid = createFormGrid();
        historyAssetFilter = new ComboBox<>();
        historySearchField = new TextField();
        historyAssetFilter.getStyleClass().add("input-field");
        historySearchField.getStyleClass().add("input-field");
        configureAssetCombo(historyAssetFilter);
        historyAssetFilter.setPromptText("Майно");
        historySearchField.setPromptText("Пошук за операцією, полем або приміткою");

        addField(grid, 0, "Майно", historyAssetFilter);
        addField(grid, 1, "Текст пошуку", historySearchField);

        HBox buttons = new HBox(12);
        Button filterButton = createPrimaryButton("Фільтрація");
        filterButton.setOnAction(event -> refreshHistoryTable());
        Button clearButton = createActionButton("Очищення фільтрів");
        clearButton.setOnAction(event -> {
            historyAssetFilter.setValue(null);
            historySearchField.clear();
            refreshHistoryTable();
        });
        buttons.getChildren().addAll(filterButton, clearButton);

        card.getChildren().addAll(title, grid, buttons);
        return card;
    }

    private void refreshAllData() {
        try {
            categories = categoryService.findAll();
            locations = locationService.findAll();
            responsiblePersons = responsiblePersonService.findAll();
            assets = assetService.findAll();
            historyEntries = assetService.findAllHistory();

            rebuildLookupMaps();
            refreshReferenceCombos();
            refreshAssetTable();
            refreshCategoryTree();
            locationTable.setItems(FXCollections.observableArrayList(locations));
            responsiblePersonTable.setItems(FXCollections.observableArrayList(responsiblePersons));
            refreshHistoryTable();
            refreshReports();
            refreshMetrics();
        } catch (Exception exception) {
            showError("Помилка завантаження", exception.getMessage());
        }
    }

    private void rebuildLookupMaps() {
        categoriesById.clear();
        locationsById.clear();
        personsById.clear();
        assetsById.clear();

        for (Category category : categories) {
            categoriesById.put(category.getId(), category);
        }
        for (Location location : locations) {
            locationsById.put(location.getId(), location);
        }
        for (ResponsiblePerson person : responsiblePersons) {
            personsById.put(person.getId(), person);
        }
        for (Asset asset : assets) {
            assetsById.put(asset.getId(), asset);
        }
    }

    private void refreshReferenceCombos() {
        replaceComboItems(assetCategoryFilter, categories, Category::getId, selectedId(assetCategoryFilter, Category::getId));
        replaceComboItems(assetLocationFilter, locations, Location::getId, selectedId(assetLocationFilter, Location::getId));
        replaceComboItems(assetResponsibleFilter, responsiblePersons, ResponsiblePerson::getId,
                selectedId(assetResponsibleFilter, ResponsiblePerson::getId));
        replaceComboItems(historyAssetFilter, assets, Asset::getId, selectedId(historyAssetFilter, Asset::getId));
    }

    private void refreshAssetTable() {
        applyAssetFilters();
    }

    private void refreshCategoryTree() {
        TreeItem<Category> root = new TreeItem<>(new Category(0L, "root", null, null));
        for (CategoryNode node : categoryService.getCategoryTree()) {
            root.getChildren().add(buildCategoryItem(node));
        }
        categoryTreeTable.setRoot(root);
        categoryTreeTable.refresh();
    }

    private TreeItem<Category> buildCategoryItem(CategoryNode categoryNode) {
        TreeItem<Category> item = new TreeItem<>(categoryNode.getCategory());
        for (CategoryNode child : categoryNode.getChildren()) {
            item.getChildren().add(buildCategoryItem(child));
        }
        return item;
    }

    private void applyAssetFilters() {
        try {
            AssetFilter filter = new AssetFilter();
            filter.setText(assetSearchField.getText());
            filter.setCategoryId(assetCategoryFilter.getValue() == null ? null : assetCategoryFilter.getValue().getId());
            filter.setLocationId(assetLocationFilter.getValue() == null ? null : assetLocationFilter.getValue().getId());
            filter.setResponsiblePersonId(assetResponsibleFilter.getValue() == null ? null : assetResponsibleFilter.getValue().getId());
            filter.setStatus(assetStatusFilter.getValue());
            filter.setMinPrice(parseOptionalPrice(assetMinPriceField.getText()));
            filter.setMaxPrice(parseOptionalPrice(assetMaxPriceField.getText()));
            filter.setPurchaseDateFrom(assetDateFromPicker.getValue());
            filter.setPurchaseDateTo(assetDateToPicker.getValue());
            assetTable.setItems(FXCollections.observableArrayList(assetService.searchAndFilter(filter)));
        } catch (ValidationException | IllegalArgumentException exception) {
            showError("Помилка фільтрації", exception.getMessage());
        }
    }

    private void clearAssetFilters() {
        assetSearchField.clear();
        assetCategoryFilter.setValue(null);
        assetLocationFilter.setValue(null);
        assetResponsibleFilter.setValue(null);
        assetStatusFilter.setValue(null);
        assetMinPriceField.clear();
        assetMaxPriceField.clear();
        assetDateFromPicker.setValue(null);
        assetDateToPicker.setValue(null);
        refreshAssetTable();
    }

    private void refreshHistoryTable() {
        String text = historySearchField == null ? null : normalize(historySearchField.getText());
        Asset selectedAsset = historyAssetFilter == null ? null : historyAssetFilter.getValue();
        List<HistoryRow> rows = new ArrayList<>();
        for (AssetHistory history : historyEntries) {
            Asset asset = assetsById.get(history.getAssetId());
            if (selectedAsset != null && !Objects.equals(selectedAsset.getId(), history.getAssetId())) {
                continue;
            }
            HistoryRow row = new HistoryRow(
                    history,
                    asset == null ? "" : asset.getInventoryNumber(),
                    asset == null ? "" : asset.getName()
            );
            if (text != null && !text.isBlank()) {
                String searchable = normalize(row.inventoryNumber() + " " + row.assetName() + " " + row.operationLabel()
                        + " " + row.fieldLabel() + " " + row.oldValue() + " " + row.newValue() + " " + row.note());
                if (!searchable.contains(text)) {
                    continue;
                }
            }
            rows.add(row);
        }
        historyTable.setItems(FXCollections.observableArrayList(rows));
    }

    private void refreshReports() {
        try {
            AssetAvailabilityReport availabilityReport = reportService.buildAvailabilityReport();
            reportTotalAssetsLabel.setText(String.valueOf(availabilityReport.getTotalAssets()));
            categoryCountTable.setItems(toCountRows(availabilityReport.getQuantityByCategory()));
            statusCountTable.setItems(toStatusRows(availabilityReport.getQuantityByStatus()));
            locationCountTable.setItems(toCountRows(availabilityReport.getQuantityByLocation()));

            AssetValuePeriodReport valueReport = reportService.buildValueReport(reportDateFromPicker.getValue(), reportDateToPicker.getValue());
            reportTotalValueLabel.setText(valueReport.getTotalValue().toPlainString());
            reportAssetCountLabel.setText(String.valueOf(valueReport.getAssetCount()));
            ObservableList<ValueRow> rows = FXCollections.observableArrayList();
            valueReport.getTotalValueByCategory().forEach((category, value) -> {
                Long count = valueReport.getQuantityByCategory().getOrDefault(category, 0L);
                rows.add(new ValueRow(category, count, value));
            });
            valueByCategoryTable.setItems(rows);
        } catch (ValidationException | IllegalStateException exception) {
            showError("Помилка формування звіту", exception.getMessage());
        }
    }

    private void refreshMetrics() {
        dashboardService.getOverviewMetrics().forEach((key, value) -> {
            Label label = metricValueLabels.get(key);
            if (label != null) {
                label.setText(value);
            }
        });
    }

    private void showAssetDialog(Asset assetToEdit) {
        boolean editing = assetToEdit != null;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Редагування майна" : "Додавання майна");
        styleDialog(dialog.getDialogPane());

        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));
        Label errorLabel = createErrorLabel();

        GridPane grid = createFormGrid();

        TextField nameField = new TextField();
        TextField inventoryField = new TextField();
        ComboBox<Category> categoryCombo = new ComboBox<>();
        TextArea descriptionArea = new TextArea();
        TextField priceField = new TextField();
        DatePicker purchaseDatePicker = new DatePicker();
        ComboBox<Location> locationCombo = new ComboBox<>();
        ComboBox<ResponsiblePerson> responsibleCombo = new ComboBox<>();
        ComboBox<AssetStatus> statusCombo = new ComboBox<>();
        TextField imagePathField = new TextField();
        Button chooseImageButton = createActionButton("Вибір файлу");
        ImageView imagePreview = new ImageView();
        imagePreview.setFitWidth(220);
        imagePreview.setFitHeight(160);
        imagePreview.setPreserveRatio(true);

        configureCategoryCombo(categoryCombo);
        configureLocationCombo(locationCombo);
        configureResponsibleCombo(responsibleCombo);
        statusCombo.setItems(FXCollections.observableArrayList(AssetStatus.values()));
        statusCombo.setConverter(createAssetStatusConverter());

        descriptionArea.setPrefRowCount(4);

        styleInputs(nameField, inventoryField, categoryCombo, descriptionArea, priceField,
                purchaseDatePicker, locationCombo, responsibleCombo, statusCombo, imagePathField);

        HBox imageBox = new HBox(10, imagePathField, chooseImageButton);
        HBox.setHgrow(imagePathField, Priority.ALWAYS);
        StackPane imagePane = new StackPane(imagePreview);
        imagePane.getStyleClass().add("image-preview-pane");
        imagePane.setPrefHeight(180);

        addField(grid, 0, "Назва майна", nameField);
        addField(grid, 1, "Інвентарний номер", inventoryField);
        addField(grid, 2, "Категорія", categoryCombo);
        addField(grid, 3, "Опис", descriptionArea);
        addField(grid, 4, "Вартість", priceField);
        addField(grid, 5, "Дата придбання", purchaseDatePicker);
        addField(grid, 6, "Приміщення", locationCombo);
        addField(grid, 7, "Відповідальна особа", responsibleCombo);
        addField(grid, 8, "Стан", statusCombo);
        addField(grid, 9, "Шлях до фото", imageBox);
        addField(grid, 10, "Попередній перегляд", imagePane);

        if (editing) {
            nameField.setText(assetToEdit.getName());
            inventoryField.setText(assetToEdit.getInventoryNumber());
            categoryCombo.setValue(categoriesById.get(assetToEdit.getCategoryId()));
            descriptionArea.setText(assetToEdit.getDescription());
            priceField.setText(assetToEdit.getPrice() == null ? "" : assetToEdit.getPrice().toPlainString());
            purchaseDatePicker.setValue(assetToEdit.getPurchaseDate());
            locationCombo.setValue(locationsById.get(assetToEdit.getLocationId()));
            responsibleCombo.setValue(personsById.get(assetToEdit.getResponsiblePersonId()));
            statusCombo.setValue(assetToEdit.getStatus());
            imagePathField.setText(assetToEdit.getImagePath());
        } else {
            statusCombo.setValue(AssetStatus.ACTIVE);
        }

        updateImagePreview(imagePathField.getText(), imagePreview);
        imagePathField.textProperty().addListener((observable, oldValue, newValue) -> updateImagePreview(newValue, imagePreview));
        chooseImageButton.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Файл зображення");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Зображення", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
            File file = chooser.showOpenDialog(getWindow());
            if (file != null) {
                imagePathField.setText(file.getAbsolutePath());
            }
        });

        content.getChildren().addAll(errorLabel, grid);
        dialog.getDialogPane().setContent(new ScrollPane(content));

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Asset asset = editing ? assetService.findById(assetToEdit.getId()) : new Asset();
                asset.setName(nameField.getText());
                asset.setInventoryNumber(inventoryField.getText());
                asset.setCategoryId(categoryCombo.getValue() == null ? null : categoryCombo.getValue().getId());
                asset.setDescription(descriptionArea.getText());
                asset.setPrice(parseRequiredPrice(priceField.getText()));
                asset.setPurchaseDate(purchaseDatePicker.getValue());
                asset.setLocationId(locationCombo.getValue() == null ? null : locationCombo.getValue().getId());
                asset.setResponsiblePersonId(responsibleCombo.getValue() == null ? null : responsibleCombo.getValue().getId());
                asset.setStatus(statusCombo.getValue());
                asset.setImagePath(imagePathField.getText());

                if (editing) {
                    assetService.update(asset);
                    setFooterStatus("Дані майна оновлено");
                } else {
                    assetService.create(asset);
                    setFooterStatus("Майно додано");
                }
                refreshAllData();
            } catch (ValidationException | IllegalArgumentException exception) {
                errorLabel.setText(exception.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    private void showAssetCardDialog(Asset selectedAsset) {
        Asset currentAsset = assetService.findById(selectedAsset.getId());

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Картка майна");
        styleDialog(dialog.getDialogPane());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));

        GridPane detailsGrid = createFormGrid();
        Label inventoryValue = createValueLabel();
        Label nameValue = createValueLabel();
        Label categoryValue = createValueLabel();
        Label descriptionValue = createValueLabel();
        Label priceValue = createValueLabel();
        Label dateValue = createValueLabel();
        Label locationValue = createValueLabel();
        Label responsibleValue = createValueLabel();
        Label statusValue = createValueLabel();
        Label imagePathValue = createValueLabel();
        ImageView imageView = new ImageView();
        imageView.setFitWidth(240);
        imageView.setFitHeight(180);
        imageView.setPreserveRatio(true);
        StackPane imagePane = new StackPane(imageView);
        imagePane.getStyleClass().add("image-preview-pane");

        addField(detailsGrid, 0, "Інвентарний номер", inventoryValue);
        addField(detailsGrid, 1, "Назва майна", nameValue);
        addField(detailsGrid, 2, "Категорія", categoryValue);
        addField(detailsGrid, 3, "Опис", descriptionValue);
        addField(detailsGrid, 4, "Вартість", priceValue);
        addField(detailsGrid, 5, "Дата придбання", dateValue);
        addField(detailsGrid, 6, "Приміщення", locationValue);
        addField(detailsGrid, 7, "Відповідальна особа", responsibleValue);
        addField(detailsGrid, 8, "Стан", statusValue);
        addField(detailsGrid, 9, "Шлях до фото", imagePathValue);
        addField(detailsGrid, 10, "Фото", imagePane);

        HBox operationBar = new HBox(10);
        Button moveButton = createActionButton("Переміщення");
        Button assignButton = createActionButton("Зміна відповідальної особи");
        Button repairButton = createActionButton("Потребує ремонту");
        Button repairedButton = createActionButton("Після ремонту");
        Button writeOffButton = createActionButton("Списання");
        operationBar.getChildren().addAll(moveButton, assignButton, repairButton, repairedButton, writeOffButton);

        TableView<AssetHistory> historyByAssetTable = new TableView<>();
        historyByAssetTable.getStyleClass().add("data-table");
        historyByAssetTable.setPlaceholder(createPlaceholderLabel());
        historyByAssetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyByAssetTable.getColumns().addAll(
                createHistoryColumn("Дата", history -> formatDateTime(history.getCreatedAt())),
                createHistoryColumn("Операція", history -> translateOperation(history.getOperationType())),
                createHistoryColumn("Поле", history -> translateField(history.getFieldName())),
                createHistoryColumn("Попереднє значення", AssetHistory::getOldValue),
                createHistoryColumn("Нове значення", AssetHistory::getNewValue),
                createHistoryColumn("Примітка", AssetHistory::getNote)
        );

        Runnable refreshCard = () -> {
            Asset freshAsset = assetService.findById(selectedAsset.getId());
            inventoryValue.setText(freshAsset.getInventoryNumber());
            nameValue.setText(freshAsset.getName());
            categoryValue.setText(getCategoryName(freshAsset.getCategoryId()));
            descriptionValue.setText(orEmpty(freshAsset.getDescription()));
            priceValue.setText(freshAsset.getPrice() == null ? "" : freshAsset.getPrice().toPlainString());
            dateValue.setText(freshAsset.getPurchaseDate() == null ? "" : freshAsset.getPurchaseDate().toString());
            locationValue.setText(getLocationName(freshAsset.getLocationId()));
            responsibleValue.setText(getResponsiblePersonName(freshAsset.getResponsiblePersonId()));
            statusValue.setText(freshAsset.getStatus() == null ? "" : freshAsset.getStatus().getDisplayName());
            imagePathValue.setText(orEmpty(freshAsset.getImagePath()));
            updateImagePreview(freshAsset.getImagePath(), imageView);
            historyByAssetTable.setItems(FXCollections.observableArrayList(assetService.findHistoryByAssetId(freshAsset.getId())));
        };

        moveButton.setOnAction(event -> {
            showMoveDialog(selectedAsset);
            refreshCard.run();
        });
        assignButton.setOnAction(event -> {
            showAssignDialog(selectedAsset);
            refreshCard.run();
        });
        repairButton.setOnAction(event -> {
            Optional<String> note = showNoteDialog("Позначення ремонту");
            note.ifPresent(value -> executeAction(() -> {
                assetService.markAsNeedsRepair(selectedAsset.getId(), value);
                refreshAllData();
                refreshCard.run();
                setFooterStatus("Стан оновлено");
            }));
        });
        repairedButton.setOnAction(event -> {
            Optional<String> note = showNoteDialog("Завершення ремонту");
            note.ifPresent(value -> executeAction(() -> {
                assetService.markAsRepaired(selectedAsset.getId(), value);
                refreshAllData();
                refreshCard.run();
                setFooterStatus("Стан оновлено");
            }));
        });
        writeOffButton.setOnAction(event -> {
            Optional<String> note = showNoteDialog("Списання");
            note.ifPresent(value -> executeAction(() -> {
                assetService.writeOffAsset(selectedAsset.getId(), value);
                refreshAllData();
                refreshCard.run();
                setFooterStatus("Майно списано");
            }));
        });

        refreshCard.run();
        content.getChildren().addAll(detailsGrid, operationBar, wrapTitledTable("Історія змін", historyByAssetTable));
        dialog.getDialogPane().setContent(new ScrollPane(content));
        dialog.showAndWait();
    }

    private void showMoveDialog(Asset asset) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Переміщення");
        styleDialog(dialog.getDialogPane());
        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));
        Label errorLabel = createErrorLabel();
        GridPane grid = createFormGrid();
        ComboBox<Location> locationCombo = new ComboBox<>();
        configureLocationCombo(locationCombo);
        locationCombo.setValue(locationsById.get(asset.getLocationId()));
        TextArea noteArea = new TextArea();
        noteArea.setPrefRowCount(3);
        styleInputs(locationCombo, noteArea);
        addField(grid, 0, "Нове приміщення", locationCombo);
        addField(grid, 1, "Примітка", noteArea);
        content.getChildren().addAll(errorLabel, grid);
        dialog.getDialogPane().setContent(content);

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                assetService.moveAsset(asset.getId(), locationCombo.getValue() == null ? null : locationCombo.getValue().getId(), noteArea.getText());
                refreshAllData();
                setFooterStatus("Майно переміщено");
            } catch (ValidationException exception) {
                errorLabel.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    private void showAssignDialog(Asset asset) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Зміна відповідальної особи");
        styleDialog(dialog.getDialogPane());
        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));
        Label errorLabel = createErrorLabel();
        GridPane grid = createFormGrid();
        ComboBox<ResponsiblePerson> personCombo = new ComboBox<>();
        configureResponsibleCombo(personCombo);
        personCombo.setValue(personsById.get(asset.getResponsiblePersonId()));
        TextArea noteArea = new TextArea();
        noteArea.setPrefRowCount(3);
        styleInputs(personCombo, noteArea);
        addField(grid, 0, "Відповідальна особа", personCombo);
        addField(grid, 1, "Примітка", noteArea);
        content.getChildren().addAll(errorLabel, grid);
        dialog.getDialogPane().setContent(content);

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                assetService.assignResponsiblePerson(asset.getId(),
                        personCombo.getValue() == null ? null : personCombo.getValue().getId(),
                        noteArea.getText());
                refreshAllData();
                setFooterStatus("Відповідальну особу оновлено");
            } catch (ValidationException exception) {
                errorLabel.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    private Optional<String> showNoteDialog(String title) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle(title);
        styleDialog(dialog.getDialogPane());
        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        TextArea noteArea = new TextArea();
        noteArea.setPrefRowCount(4);
        noteArea.getStyleClass().add("input-field");
        dialog.getDialogPane().setContent(noteArea);
        dialog.setResultConverter(buttonType -> buttonType == saveButtonType ? noteArea.getText() : null);
        return dialog.showAndWait();
    }

    private void showCategoryDialog(Category categoryToEdit) {
        boolean editing = categoryToEdit != null;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Редагування категорії" : "Додавання категорії");
        styleDialog(dialog.getDialogPane());
        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));
        Label errorLabel = createErrorLabel();
        GridPane grid = createFormGrid();

        TextField nameField = new TextField();
        ComboBox<Category> parentCombo = new ComboBox<>();
        TextArea descriptionArea = new TextArea();
        descriptionArea.setPrefRowCount(4);
        styleInputs(nameField, parentCombo, descriptionArea);

        configureCategoryCombo(parentCombo);
        if (editing) {
            List<Category> parentOptions = new ArrayList<>(categories);
            parentOptions.removeIf(item -> Objects.equals(item.getId(), categoryToEdit.getId()));
            parentCombo.setItems(FXCollections.observableArrayList(parentOptions));
            parentCombo.setConverter(createCategoryConverter());
        }

        addField(grid, 0, "Назва", nameField);
        addField(grid, 1, "Батьківська категорія", parentCombo);
        addField(grid, 2, "Опис", descriptionArea);

        if (editing) {
            nameField.setText(categoryToEdit.getName());
            parentCombo.setValue(categoriesById.get(categoryToEdit.getParentId()));
            descriptionArea.setText(categoryToEdit.getDescription());
        }

        content.getChildren().addAll(errorLabel, grid);
        dialog.getDialogPane().setContent(content);

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Category category = editing ? categoryService.findById(categoryToEdit.getId()) : new Category();
                category.setName(nameField.getText());
                category.setParentId(parentCombo.getValue() == null ? null : parentCombo.getValue().getId());
                category.setDescription(descriptionArea.getText());
                if (editing) {
                    categoryService.update(category);
                    setFooterStatus("Категорію оновлено");
                } else {
                    categoryService.create(category);
                    setFooterStatus("Категорію додано");
                }
                refreshAllData();
            } catch (ValidationException exception) {
                errorLabel.setText(exception.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    private void showLocationDialog(Location locationToEdit) {
        boolean editing = locationToEdit != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Редагування приміщення" : "Додавання приміщення");
        styleDialog(dialog.getDialogPane());
        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));
        Label errorLabel = createErrorLabel();
        GridPane grid = createFormGrid();

        TextField nameField = new TextField();
        TextField buildingField = new TextField();
        TextField roomField = new TextField();
        TextArea descriptionArea = new TextArea();
        descriptionArea.setPrefRowCount(4);
        styleInputs(nameField, buildingField, roomField, descriptionArea);

        addField(grid, 0, "Назва", nameField);
        addField(grid, 1, "Корпус", buildingField);
        addField(grid, 2, "Номер приміщення", roomField);
        addField(grid, 3, "Опис", descriptionArea);

        if (editing) {
            nameField.setText(locationToEdit.getName());
            buildingField.setText(locationToEdit.getBuilding());
            roomField.setText(locationToEdit.getRoomNumber());
            descriptionArea.setText(locationToEdit.getDescription());
        }

        content.getChildren().addAll(errorLabel, grid);
        dialog.getDialogPane().setContent(content);
        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Location location = editing ? locationService.findById(locationToEdit.getId()) : new Location();
                location.setName(nameField.getText());
                location.setBuilding(buildingField.getText());
                location.setRoomNumber(roomField.getText());
                location.setDescription(descriptionArea.getText());
                if (editing) {
                    locationService.update(location);
                    setFooterStatus("Приміщення оновлено");
                } else {
                    locationService.create(location);
                    setFooterStatus("Приміщення додано");
                }
                refreshAllData();
            } catch (ValidationException exception) {
                errorLabel.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    private void showResponsiblePersonDialog(ResponsiblePerson personToEdit) {
        boolean editing = personToEdit != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Редагування відповідальної особи" : "Додавання відповідальної особи");
        styleDialog(dialog.getDialogPane());
        ButtonType saveButtonType = new ButtonType("Збереження", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPadding(new Insets(12));
        Label errorLabel = createErrorLabel();
        GridPane grid = createFormGrid();

        TextField nameField = new TextField();
        TextField positionField = new TextField();
        TextField departmentField = new TextField();
        TextField phoneField = new TextField();
        TextField emailField = new TextField();
        styleInputs(nameField, positionField, departmentField, phoneField, emailField);

        addField(grid, 0, "ПІБ", nameField);
        addField(grid, 1, "Посада", positionField);
        addField(grid, 2, "Підрозділ", departmentField);
        addField(grid, 3, "Телефон", phoneField);
        addField(grid, 4, "Email", emailField);

        if (editing) {
            nameField.setText(personToEdit.getFullName());
            positionField.setText(personToEdit.getPosition());
            departmentField.setText(personToEdit.getDepartment());
            phoneField.setText(personToEdit.getPhone());
            emailField.setText(personToEdit.getEmail());
        }

        content.getChildren().addAll(errorLabel, grid);
        dialog.getDialogPane().setContent(content);
        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                ResponsiblePerson person = editing ? responsiblePersonService.findById(personToEdit.getId()) : new ResponsiblePerson();
                person.setFullName(nameField.getText());
                person.setPosition(positionField.getText());
                person.setDepartment(departmentField.getText());
                person.setPhone(phoneField.getText());
                person.setEmail(emailField.getText());
                if (editing) {
                    responsiblePersonService.update(person);
                    setFooterStatus("Відповідальну особу оновлено");
                } else {
                    responsiblePersonService.create(person);
                    setFooterStatus("Відповідальну особу додано");
                }
                refreshAllData();
            } catch (ValidationException exception) {
                errorLabel.setText(exception.getMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    private void handleWriteOff(Asset asset) {
        Optional<String> note = showNoteDialog("Списання");
        note.ifPresent(value -> executeAction(() -> {
            assetService.writeOffAsset(asset.getId(), value);
            refreshAllData();
            setFooterStatus("Майно списано");
        }));
    }

    private void handleDeleteAsset(Asset asset) {
        if (!confirmAction("Видалення майна", "Обраний запис буде видалено або попередньо списано.")) {
            return;
        }
        executeAction(() -> {
            boolean deleted = assetService.deleteById(asset.getId());
            refreshAllData();
            setFooterStatus(deleted ? "Майно видалено" : "Майно переведено до стану списання");
        });
    }

    private void exportAssetsToCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Експорт майна");
        chooser.setInitialFileName("assets.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = chooser.showSaveDialog(getWindow());
        if (file != null) {
            executeAction(() -> {
                csvExportService.exportAssets(new ArrayList<>(assetTable.getItems()), file.toPath());
                setFooterStatus("CSV сформовано");
            });
        }
    }

    private void exportAvailabilityReport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Експорт звіту про наявність");
        chooser.setInitialFileName("availability-report.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = chooser.showSaveDialog(getWindow());
        if (file != null) {
            executeAction(() -> {
                csvExportService.exportAvailabilityReport(reportService.buildAvailabilityReport(), file.toPath());
                setFooterStatus("CSV сформовано");
            });
        }
    }

    private void exportValueReport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Експорт звіту про вартість");
        chooser.setInitialFileName("value-report.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = chooser.showSaveDialog(getWindow());
        if (file != null) {
            executeAction(() -> {
                csvExportService.exportValueReport(
                        reportService.buildValueReport(reportDateFromPicker.getValue(), reportDateToPicker.getValue()),
                        file.toPath()
                );
                setFooterStatus("CSV сформовано");
            });
        }
    }

    private void executeAction(Runnable action) {
        try {
            action.run();
        } catch (ValidationException | IllegalStateException exception) {
            showError("Помилка операції", exception.getMessage());
        }
    }

    private void showSection(String sectionName) {
        contentHolder.getChildren().setAll(controller.getSection(sectionName));
        updateActiveButton(sectionName);
    }

    private void updateActiveButton(String activeSectionName) {
        for (Button button : navigationButtons) {
            button.getStyleClass().remove("nav-button-active");
            if (button.getText().equals(activeSectionName)) {
                button.getStyleClass().add("nav-button-active");
            }
        }
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.getStyleClass().add("header");
        header.setPadding(new Insets(22, 28, 22, 28));
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titles = new VBox(4);
        Label appTitle = new Label("InvenTrack");
        appTitle.getStyleClass().add("app-title");
        Label subtitle = new Label("Облік майна установи");
        subtitle.getStyleClass().add("app-subtitle");
        titles.getChildren().addAll(appTitle, subtitle);
        header.getChildren().add(titles);
        return header;
    }

    private HBox createFooter() {
        HBox footer = new HBox(16);
        footer.getStyleClass().add("footer");
        footer.setPadding(new Insets(14, 28, 14, 28));
        footer.setAlignment(Pos.CENTER_LEFT);

        Label studentInfo = new Label("Назарчук Олександр Андрійович, ІО-42");
        studentInfo.getStyleClass().add("footer-text");
        footerStatusLabel.getStyleClass().add("footer-text");
        footerStatusLabel.setAlignment(Pos.CENTER_RIGHT);
        footerStatusLabel.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> !footerStatusLabel.getText().isBlank(),
                footerStatusLabel.textProperty()
        ));
        footerStatusLabel.managedProperty().bind(footerStatusLabel.visibleProperty());

        footer.getChildren().addAll(studentInfo, spacer(), footerStatusLabel);
        return footer;
    }

    private VBox createSectionHeader(String titleText, String descriptionText) {
        VBox titleBlock = new VBox(6);
        Label title = new Label(titleText);
        title.getStyleClass().add("section-title");
        Label description = new Label(descriptionText);
        description.getStyleClass().add("section-description");
        description.setWrapText(true);
        titleBlock.getChildren().addAll(title, description);
        return titleBlock;
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        return grid;
    }

    private void addField(GridPane grid, int rowIndex, String labelText, Node node) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        GridPane.setHgrow(node, Priority.ALWAYS);
        grid.add(label, 0, rowIndex);
        grid.add(node, 1, rowIndex);
    }

    private void configureCategoryCombo(ComboBox<Category> comboBox) {
        comboBox.setConverter(createCategoryConverter());
        comboBox.setItems(FXCollections.observableArrayList(categories));
        comboBox.getStyleClass().add("input-field");
    }

    private void configureLocationCombo(ComboBox<Location> comboBox) {
        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Location object) {
                return object == null ? "" : object.getName();
            }

            @Override
            public Location fromString(String string) {
                return null;
            }
        });
        comboBox.setItems(FXCollections.observableArrayList(locations));
        comboBox.getStyleClass().add("input-field");
    }

    private void configureResponsibleCombo(ComboBox<ResponsiblePerson> comboBox) {
        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(ResponsiblePerson object) {
                return object == null ? "" : object.getFullName();
            }

            @Override
            public ResponsiblePerson fromString(String string) {
                return null;
            }
        });
        comboBox.setItems(FXCollections.observableArrayList(responsiblePersons));
        comboBox.getStyleClass().add("input-field");
    }

    private void configureAssetCombo(ComboBox<Asset> comboBox) {
        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Asset object) {
                return object == null ? "" : object.getInventoryNumber() + " - " + object.getName();
            }

            @Override
            public Asset fromString(String string) {
                return null;
            }
        });
        comboBox.setItems(FXCollections.observableArrayList(assets));
        comboBox.getStyleClass().add("input-field");
    }

    private StringConverter<Category> createCategoryConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Category object) {
                return object == null ? "" : object.getName();
            }

            @Override
            public Category fromString(String string) {
                return null;
            }
        };
    }

    private StringConverter<AssetStatus> createAssetStatusConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(AssetStatus object) {
                return object == null ? "" : object.getDisplayName();
            }

            @Override
            public AssetStatus fromString(String string) {
                return null;
            }
        };
    }

    private Label createPlaceholderLabel() {
        Label label = new Label("Немає даних для відображення");
        label.getStyleClass().add("section-text");
        return label;
    }

    private Label createErrorLabel() {
        Label label = new Label();
        label.getStyleClass().add("error-label");
        label.setWrapText(true);
        return label;
    }

    private Label createValueLabel() {
        Label label = new Label();
        label.getStyleClass().add("value-label");
        label.setWrapText(true);
        return label;
    }

    private Label createMetricLabel() {
        Label label = new Label("0");
        label.getStyleClass().add("metric-value");
        return label;
    }

    private HBox createSummaryCard(String title, Label valueLabel) {
        HBox card = new HBox(10);
        card.getStyleClass().add("metrics-card");
        card.setAlignment(Pos.CENTER_LEFT);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-name");
        card.getChildren().addAll(titleLabel, spacer(), valueLabel);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private <T> TableColumn<T, String> createTextColumn(String title, Function<T, String> extractor) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(orEmpty(extractor.apply(data.getValue()))));
        return column;
    }

    private TableColumn<AssetHistory, String> createHistoryColumn(String title, Function<AssetHistory, String> extractor) {
        TableColumn<AssetHistory, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(orEmpty(extractor.apply(data.getValue()))));
        return column;
    }

    private TableView<CountRow> createCountTable(String title) {
        TableView<CountRow> table = new TableView<>();
        table.getStyleClass().add("data-table");
        table.setPlaceholder(createPlaceholderLabel());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns().addAll(
                createTextColumn(title, CountRow::name),
                createTextColumn("Кількість", row -> String.valueOf(row.amount()))
        );
        return table;
    }

    private VBox wrapTitledTable(String title, TableView<?> table) {
        VBox box = new VBox(10);
        Label label = new Label(title);
        label.getStyleClass().add("card-title");
        VBox.setVgrow(table, Priority.ALWAYS);
        box.getChildren().addAll(label, table);
        return box;
    }

    private void styleInputs(Node... nodes) {
        for (Node node : nodes) {
            node.getStyleClass().add("input-field");
        }
    }

    private Button createPrimaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("app-button", "app-button-primary");
        return button;
    }

    private Button createActionButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("app-button", "app-button-secondary");
        return button;
    }

    private HBox spacer() {
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private void styleDialog(DialogPane dialogPane) {
        dialogPane.getStylesheets().add(getClass().getResource("/styles/application.css").toExternalForm());
        dialogPane.getStyleClass().add("dialog-pane-custom");
    }

    private void updateImagePreview(String imagePath, ImageView imageView) {
        if (imagePath == null || imagePath.isBlank()) {
            imageView.setImage(null);
            return;
        }
        File file = Path.of(imagePath).toFile();
        if (!file.exists()) {
            imageView.setImage(null);
            return;
        }
        try {
            imageView.setImage(new Image(file.toURI().toString(), 220, 160, true, true, true));
        } catch (Exception exception) {
            imageView.setImage(null);
        }
    }

    private Window getWindow() {
        return contentHolder.getScene() == null ? null : contentHolder.getScene().getWindow();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        styleDialog(alert.getDialogPane());
        alert.showAndWait();
    }

    private boolean confirmAction(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        styleDialog(alert.getDialogPane());
        return alert.showAndWait().filter(result -> result == ButtonType.OK).isPresent();
    }

    private Asset getSelectedAsset() {
        Asset selectedAsset = assetTable.getSelectionModel().getSelectedItem();
        if (selectedAsset == null) {
            showError("Операція недоступна", "Запис майна не вибрано");
        }
        return selectedAsset;
    }

    private Category getSelectedCategory() {
        TreeItem<Category> item = categoryTreeTable.getSelectionModel().getSelectedItem();
        if (item == null || item.getValue() == null || item.getValue().getId() == 0L) {
            showError("Операція недоступна", "Категорію не вибрано");
            return null;
        }
        return item.getValue();
    }

    private BigDecimal parseRequiredPrice(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Поле обов'язкове");
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            throw new ValidationException("Некоректне значення вартості");
        }
    }

    private BigDecimal parseOptionalPrice(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            throw new ValidationException("Некоректне значення вартості");
        }
    }

    private String getCategoryName(Long categoryId) {
        Category category = categoryId == null ? null : categoriesById.get(categoryId);
        return category == null ? "" : category.getName();
    }

    private String getLocationName(Long locationId) {
        Location location = locationId == null ? null : locationsById.get(locationId);
        return location == null ? "" : location.getName();
    }

    private String getResponsiblePersonName(Long personId) {
        ResponsiblePerson person = personId == null ? null : personsById.get(personId);
        return person == null ? "" : person.getFullName();
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME_FORMATTER.format(dateTime);
    }

    private String translateOperation(String value) {
        if (value == null) {
            return "";
        }
        return switch (value) {
            case "CREATE" -> "Створення";
            case "UPDATE" -> "Оновлення";
            case "MOVE" -> "Переміщення";
            case "ASSIGN" -> "Зміна відповідальної особи";
            case "REPAIR_START" -> "Потребує ремонту";
            case "REPAIR_END" -> "Після ремонту";
            case "WRITE_OFF" -> "Списання";
            default -> value;
        };
    }

    private String translateStatusName(String value) {
        if (value == null) {
            return "";
        }
        try {
            return AssetStatus.valueOf(value).getDisplayName();
        } catch (IllegalArgumentException exception) {
            return value;
        }
    }

    private String translateField(String value) {
        if (value == null) {
            return "";
        }
        return switch (value) {
            case "inventoryNumber" -> "Інвентарний номер";
            case "name" -> "Назва";
            case "categoryId" -> "Категорія";
            case "description" -> "Опис";
            case "price" -> "Вартість";
            case "purchaseDate" -> "Дата придбання";
            case "locationId" -> "Приміщення";
            case "responsiblePersonId" -> "Відповідальна особа";
            case "status" -> "Стан";
            case "imagePath" -> "Шлях до фото";
            default -> value;
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase().trim();
    }

    private String orEmpty(String value) {
        return value == null ? "" : value;
    }

    private ObservableList<CountRow> toCountRows(Map<String, Long> values) {
        ObservableList<CountRow> rows = FXCollections.observableArrayList();
        values.forEach((name, amount) -> rows.add(new CountRow(name, amount)));
        return rows;
    }

    private ObservableList<CountRow> toStatusRows(Map<String, Long> values) {
        ObservableList<CountRow> rows = FXCollections.observableArrayList();
        values.forEach((name, amount) -> rows.add(new CountRow(translateStatusName(name), amount)));
        return rows;
    }

    private void setFooterStatus(String text) {
        footerStatusLabel.setText(text);
    }

    private <T> Long selectedId(ComboBox<T> comboBox, Function<T, Long> idExtractor) {
        if (comboBox == null || comboBox.getValue() == null) {
            return null;
        }
        return idExtractor.apply(comboBox.getValue());
    }

    private <T> void replaceComboItems(ComboBox<T> comboBox, List<T> items, Function<T, Long> idExtractor, Long selectedId) {
        if (comboBox == null) {
            return;
        }
        comboBox.setItems(FXCollections.observableArrayList(items));
        if (selectedId == null) {
            comboBox.setValue(null);
            return;
        }
        for (T item : items) {
            if (Objects.equals(idExtractor.apply(item), selectedId)) {
                comboBox.setValue(item);
                return;
            }
        }
        comboBox.setValue(null);
    }

    private record HistoryRow(
            AssetHistory history,
            String inventoryNumber,
            String assetName
    ) {
        String formattedDate() {
            return history.getCreatedAt() == null ? "" : DATE_TIME_FORMATTER.format(history.getCreatedAt());
        }

        String operationLabel() {
            return switch (history.getOperationType()) {
                case "CREATE" -> "Створення";
                case "UPDATE" -> "Оновлення";
                case "MOVE" -> "Переміщення";
                case "ASSIGN" -> "Зміна відповідальної особи";
                case "REPAIR_START" -> "Потребує ремонту";
                case "REPAIR_END" -> "Після ремонту";
                case "WRITE_OFF" -> "Списання";
                default -> history.getOperationType();
            };
        }

        String fieldLabel() {
            return switch (history.getFieldName()) {
                case "inventoryNumber" -> "Інвентарний номер";
                case "name" -> "Назва";
                case "categoryId" -> "Категорія";
                case "description" -> "Опис";
                case "price" -> "Вартість";
                case "purchaseDate" -> "Дата придбання";
                case "locationId" -> "Приміщення";
                case "responsiblePersonId" -> "Відповідальна особа";
                case "status" -> "Стан";
                case "imagePath" -> "Шлях до фото";
                case null -> "";
                default -> history.getFieldName();
            };
        }

        String oldValue() {
            return history.getOldValue() == null ? "" : history.getOldValue();
        }

        String newValue() {
            return history.getNewValue() == null ? "" : history.getNewValue();
        }

        String note() {
            return history.getNote() == null ? "" : history.getNote();
        }
    }

    private record CountRow(String name, long amount) {
    }

    private record ValueRow(String categoryName, long assetCount, BigDecimal totalValue) {
    }
}
