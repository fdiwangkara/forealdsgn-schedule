package com.foreal.mentoring.fx;

import com.foreal.mentoring.model.Account;
import com.foreal.mentoring.model.Admin;
import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.BookingStatus;
import com.foreal.mentoring.model.CourseMonthKey;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringClass;
import com.foreal.mentoring.model.MentoringSlot;
import com.foreal.mentoring.model.MentoringTopic;
import com.foreal.mentoring.model.Role;
import com.foreal.mentoring.model.SlotStatus;
import com.foreal.mentoring.model.TokenGrantRecord;
import com.foreal.mentoring.service.MentoringService;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ForealMentoringApp extends Application {

    private static final DateTimeFormatter DATE_LONG_FMT =
            DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US);
    private static final DateTimeFormatter MONTH_LONG_FMT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US);
    private static final DateTimeFormatter MONTH_SHORT_FMT =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.US);
    private static final DateTimeFormatter MONTH_CODE_FMT =
            DateTimeFormatter.ofPattern("MMM", Locale.US);
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final MentoringService service = new MentoringService();

    private String currentUserId;
    private String currentView = "book";
    private String selectedClassId;
    private String adminTopicClassId;
    private YearMonth calendarMonth = YearMonth.now();
    private LocalDate selectedDate;

    private StackPane rootStack;
    private Scene mainScene;
    private BorderPane appShell;
    private VBox sidebar;
    private StackPane loginLayer;
    private VBox sidebarNavBox;
    private Label avatarLabel;
    private Label userNameLabel;
    private Label userRoleLabel;
    private VBox workspaceContainer;
    private StackPane modalOverlay;
    private Label toastLabel;
    private PauseTransition toastTimer;
    private boolean lastWideLayout = true;

    public static void launchApp(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        loadBundledFonts();
        seedInitialData();

        appShell = new BorderPane();
        appShell.getStyleClass().add("root");

        sidebar = buildSidebar();
        appShell.setLeft(sidebar);

        workspaceContainer = new VBox();
        workspaceContainer.setPadding(new Insets(34, 40, 56, 40));
        workspaceContainer.setMaxWidth(1180);

        ScrollPane scrollPane = new ScrollPane(workspaceContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("workspace-scroll");
        appShell.setCenter(scrollPane);

        loginLayer = new StackPane();
        loginLayer.setStyle("-fx-background-color: #FFFFFF;");

        modalOverlay = new StackPane();
        modalOverlay.getStyleClass().add("modal-backdrop");
        modalOverlay.setVisible(false);
        modalOverlay.setManaged(false);
        modalOverlay.setOnMouseClicked(e -> {
            if (e.getTarget() == modalOverlay) {
                closeModal();
            }
        });

        toastLabel = new Label();
        toastLabel.getStyleClass().add("toast");
        toastLabel.setVisible(false);
        toastLabel.setManaged(false);
        StackPane.setAlignment(toastLabel, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toastLabel, new Insets(0, 22, 22, 0));

        rootStack = new StackPane(appShell, loginLayer, modalOverlay, toastLabel);

        mainScene = new Scene(rootStack, 1220, 780);
        String cssUrl = ForealMentoringApp.class.getResource("/styles/app.css").toExternalForm();
        mainScene.getStylesheets().add(cssUrl);

        mainScene.widthProperty().addListener((obs, oldVal, newVal) ->
                applyResponsiveLayout(newVal.doubleValue()));

        stage.setTitle("foreal.dsgn Mentoring");
        stage.setMinWidth(680);
        stage.setMinHeight(540);
        stage.setScene(mainScene);
        stage.show();

        refreshAll();
    }

    private void applyResponsiveLayout(double width) {
        if (sidebar != null) {
            double sbWidth = width < 960 ? 204 : 240;
            sidebar.setPrefWidth(sbWidth);
            sidebar.setMinWidth(sbWidth);
            sidebar.setMaxWidth(sbWidth);
        }
        if (workspaceContainer != null) {
            if (width < 840) {
                workspaceContainer.setPadding(new Insets(22, 20, 40, 20));
            } else {
                workspaceContainer.setPadding(new Insets(34, 40, 56, 40));
            }
        }
        boolean wide = width >= 960;
        if (wide != lastWideLayout) {
            lastWideLayout = wide;
            Account user = getCurrentUser();
            if (user != null && user.isLoggedIn() && "book".equals(currentView)) {
                renderWorkspace();
            }
        }
    }

    private void loadBundledFonts() {
        String[] fontFiles = {
                "/fonts/BricolageGrotesque-SemiBold.ttf",
                "/fonts/BricolageGrotesque-Bold.ttf",
                "/fonts/BricolageGrotesque-ExtraBold.ttf",
                "/fonts/Manrope-Regular.ttf",
                "/fonts/Manrope-Medium.ttf",
                "/fonts/Manrope-SemiBold.ttf",
                "/fonts/Manrope-Bold.ttf"
        };
        for (String path : fontFiles) {
            var stream = ForealMentoringApp.class.getResourceAsStream(path);
            if (stream != null) {
                Font.loadFont(stream, 14);
            }
        }
    }

    private void seedInitialData() {
        Admin admin = service.registerAdmin("admin.foreal", "Admin foreal.dsgn", "admin@foreal.dsgn", "Mentoring Ops", "admin123");
        service.login(admin.getId());

        Mentee mentee = service.registerMentee("filo", "Filo", "filo@example.com", "081234567890", "filo123");
        service.login(mentee.getId());

        MentoringClass figmaClass = service.createClass(
                admin.getId(),
                "Figma Fundamental",
                "Core Figma interface, auto-layout systems, components, and prototyping.",
                "Mentor Dimas"
        );

        service.addTopic(admin.getId(), figmaClass.getId(), "Figma Interface & Frames",
                "Workspace navigation, frames, grids, and layout foundations.");
        service.addTopic(admin.getId(), figmaClass.getId(), "Auto-Layout & Responsive Grids",
                "Building flexible, responsive UI containers and spacing rules.");
        service.addTopic(admin.getId(), figmaClass.getId(), "Components & Design Tokens",
                "Reusable variants, color styles, and typography scale.");
        service.addTopic(admin.getId(), figmaClass.getId(), "Interactive Prototyping & Handoff",
                "Component states, flows, and developer handoff preparation.");

        LocalDate today = LocalDate.now();
        YearMonth janYm = today.getMonthValue() == 1
                ? YearMonth.from(today)
                : YearMonth.of(today.getYear() + 1, 1);

        LocalDate j1 = janYm.atDay(Math.max(today.getMonthValue() == 1 ? today.getDayOfMonth() + 1 : 6, 6));
        LocalDate j2 = janYm.atDay(Math.min(j1.getDayOfMonth() + 6, janYm.lengthOfMonth()));
        LocalDate j3 = janYm.atDay(Math.min(j2.getDayOfMonth() + 7, janYm.lengthOfMonth()));
        LocalDate j4 = janYm.atDay(Math.min(j3.getDayOfMonth() + 7, janYm.lengthOfMonth()));

        service.createSlot(admin.getId(), figmaClass.getId(), j1, LocalTime.of(10, 0), LocalTime.of(11, 0),
                "Mentor Dimas", "Available Session");
        service.createSlot(admin.getId(), figmaClass.getId(), j2, LocalTime.of(14, 0), LocalTime.of(15, 0),
                "Mentor Dimas", "Available Session");
        service.createSlot(admin.getId(), figmaClass.getId(), j3, LocalTime.of(10, 0), LocalTime.of(11, 0),
                "Mentor Dimas", "Available Session");
        service.createSlot(admin.getId(), figmaClass.getId(), j4, LocalTime.of(19, 0), LocalTime.of(20, 0),
                "Mentor Dimas", "Available Session");

        currentUserId = null;
        currentView = "book";
        calendarMonth = janYm;
        selectedClassId = figmaClass.getId();
        adminTopicClassId = figmaClass.getId();
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(240);
        sidebar.setMinWidth(240);
        sidebar.setMaxWidth(240);

        VBox topSection = new VBox(26);
        Node logo = ForealLogoView.create(36);
        HBox logoWrap = new HBox(logo);
        logoWrap.setPadding(new Insets(0, 0, 0, 8));
        logoWrap.setCursor(javafx.scene.Cursor.HAND);
        logoWrap.setOnMouseClicked(e -> {
            Account user = getCurrentUser();
            if (user != null) {
                currentView = user.getRole() == Role.ADMIN ? "schedule" : "book";
                refreshAll();
            }
        });

        sidebarNavBox = new VBox(4);
        topSection.getChildren().addAll(logoWrap, sidebarNavBox);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        avatarLabel = new Label("?");
        avatarLabel.getStyleClass().add("avatar-circle");

        userNameLabel = new Label("Sign in");
        userNameLabel.setStyle("-fx-font-weight: 700; -fx-font-size: 13px; -fx-text-fill: #1246A2;");

        userRoleLabel = new Label("Account settings");
        userRoleLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: rgba(18, 70, 162, 0.68);");

        VBox userText = new VBox(1, userNameLabel, userRoleLabel);
        HBox.setHgrow(userText, Priority.ALWAYS);

        HBox userCard = new HBox(10, avatarLabel, userText);
        userCard.setAlignment(Pos.CENTER_LEFT);
        userCard.getStyleClass().add("user-card");
        userCard.setOnMouseClicked(e -> openAccountSettingsModal());

        sidebar.getChildren().addAll(topSection, spacer, userCard);
        return sidebar;
    }

    private Account getCurrentUser() {
        if (currentUserId == null) {
            return null;
        }
        return service.getAllAccounts().stream()
                .filter(a -> a.getId().equals(currentUserId))
                .findFirst()
                .orElse(null);
    }

    private void syncStateSelections() {
        List<MentoringClass> allClasses = service.getAllClasses();
        List<MentoringClass> activeClasses = service.getActiveClasses();
        if (selectedClassId == null || activeClasses.stream().noneMatch(c -> c.getId().equals(selectedClassId))) {
            selectedClassId = !activeClasses.isEmpty()
                    ? activeClasses.get(0).getId()
                    : (!allClasses.isEmpty() ? allClasses.get(0).getId() : null);
        }
        if (adminTopicClassId == null || allClasses.stream().noneMatch(c -> c.getId().equals(adminTopicClassId))) {
            adminTopicClassId = !allClasses.isEmpty() ? allClasses.get(0).getId() : null;
        }

        Account user = getCurrentUser();
        if (user instanceof Mentee mentee && mentee.isLoggedIn() && selectedClassId != null) {
            if (mentee.getTokenBalanceFor(selectedClassId, calendarMonth) == 0) {
                mentee.getCourseMonthlyTokens().entrySet().stream()
                        .filter(e -> e.getKey().classId().equals(selectedClassId) && e.getValue() > 0)
                        .map(e -> e.getKey().month())
                        .findFirst()
                        .ifPresent(ym -> calendarMonth = ym);
            }
            if (mentee.getTokenBalanceFor(selectedClassId, calendarMonth) > 0) {
                Set<LocalDate> bookedDates = getConfirmedBookedDates(mentee);
                if (selectedDate == null
                        || !YearMonth.from(selectedDate).equals(calendarMonth)
                        || selectedDate.isBefore(LocalDate.now())
                        || bookedDates.contains(selectedDate)) {
                    List<MentoringSlot> classSlots = service.getAvailableSlots(mentee.getId(), selectedClassId);
                    selectedDate = classSlots.stream()
                            .map(MentoringSlot::getDate)
                            .filter(d -> YearMonth.from(d).equals(calendarMonth))
                            .filter(d -> !d.isBefore(LocalDate.now()) && !bookedDates.contains(d))
                            .findFirst()
                            .orElse(null);
                }
            } else {
                selectedDate = null;
            }
        } else {
            selectedDate = null;
        }
    }

    private void refreshAll() {
        Account user = getCurrentUser();
        if (user == null || !user.isLoggedIn()) {
            appShell.setVisible(false);
            appShell.setManaged(false);
            loginLayer.setVisible(true);
            loginLayer.setManaged(true);
            renderLoginPage();
            return;
        }

        loginLayer.setVisible(false);
        loginLayer.setManaged(false);
        appShell.setVisible(true);
        appShell.setManaged(true);

        syncStateSelections();
        renderSidebar();
        renderWorkspace();
    }

    private void renderLoginPage() {
        loginLayer.getChildren().clear();

        Node logo = ForealLogoView.create(36);
        Label titleLbl = new Label("Sign in to foreal.dsgn");
        titleLbl.setStyle("-fx-font-family: 'Bricolage Grotesque'; -fx-font-size: 24px; -fx-font-weight: 800; -fx-text-fill: #1246A2;");

        Label subLbl = new Label("Mentoring scheduling portal");
        subLbl.getStyleClass().add("subtitle");

        VBox header = new VBox(12, logo, new VBox(3, titleLbl, subLbl));
        header.setAlignment(Pos.CENTER_LEFT);

        Label alertLbl = createHiddenAlert();

        TextField userField = new TextField();
        userField.setPromptText("Username");
        userField.getStyleClass().add("input-field");

        PasswordField passField = new PasswordField();
        passField.setPromptText("Password");
        passField.getStyleClass().add("input-field");

        Runnable doLogin = () -> {
            try {
                Account logged = service.authenticate(userField.getText(), passField.getText());
                currentUserId = logged.getId();
                currentView = logged.getRole() == Role.ADMIN ? "schedule" : "book";
                showToast("Welcome back, " + logged.getFullName() + ".");
                refreshAll();
            } catch (RuntimeException ex) {
                showAlert(alertLbl, ex.getMessage());
            }
        };

        passField.setOnAction(e -> doLogin.run());
        userField.setOnAction(e -> passField.requestFocus());

        Button signInBtn = new Button("Sign in");
        signInBtn.getStyleClass().add("btn-primary");
        signInBtn.setMaxWidth(Double.MAX_VALUE);
        signInBtn.setStyle("-fx-background-radius: 10; -fx-padding: 11 18 11 18;");
        signInBtn.setOnAction(e -> doLogin.run());

        Label noteLbl = new Label("Accounts are created by an Admin.");
        noteLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(18, 70, 162, 0.52);");

        VBox formBox = new VBox(14,
                header,
                createLabeledField("Username", userField),
                createLabeledField("Password", passField),
                alertLbl,
                signInBtn,
                noteLbl
        );
        formBox.setMaxWidth(340);
        formBox.setPrefWidth(340);
        formBox.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane centerPane = new StackPane(formBox);
        centerPane.setPadding(new Insets(32));
        centerPane.setStyle("-fx-background-color: #FFFFFF;");
        StackPane.setAlignment(formBox, Pos.CENTER);

        loginLayer.setPadding(Insets.EMPTY);
        loginLayer.getChildren().add(centerPane);
    }

    private void renderSidebar() {
        sidebarNavBox.getChildren().clear();
        Account user = getCurrentUser();
        if (user == null) {
            avatarLabel.setText("?");
            userNameLabel.setText("Sign in");
            userRoleLabel.setText("Select account");
            return;
        }

        avatarLabel.setText(initials(user.getFullName()));
        userNameLabel.setText(user.getFullName());
        userRoleLabel.setText(user.isLoggedIn()
                ? (user.getRole() == Role.ADMIN ? "Admin" : "Mentee")
                : "Signed out");

        if (user instanceof Mentee mentee) {
            Label sectionLabel = new Label("MENTORING");
            sectionLabel.getStyleClass().add("side-section-label");

            int totalTokens = mentee.getTokenBalance();
            int confirmedBookings = mentee.isLoggedIn()
                    ? (int) service.getMenteeBookings(mentee.getId()).stream()
                            .filter(b -> b.getStatus() == BookingStatus.CONFIRMED)
                            .count()
                    : 0;

            sidebarNavBox.getChildren().addAll(
                    sectionLabel,
                    createSideNavButton("Book Schedule", String.valueOf(totalTokens), "book".equals(currentView), () -> {
                        currentView = "book";
                        refreshAll();
                    }),
                    createSideNavButton("My Bookings", String.valueOf(confirmedBookings), "bookings".equals(currentView), () -> {
                        currentView = "bookings";
                        refreshAll();
                    }),
                    createSideNavButton("Top Up via WhatsApp", null, false, this::openWhatsAppModal)
            );
        } else if (user instanceof Admin admin) {
            Label sectionLabel = new Label("ADMIN");
            sectionLabel.getStyleClass().add("side-section-label");

            int classCount = service.getAllClasses().size();
            int slotCount = admin.isLoggedIn() ? service.getAllSlots(admin.getId()).size() : 0;
            int topicCount = service.getTopicsByClass(adminTopicClassId).size();

            sidebarNavBox.getChildren().addAll(
                    sectionLabel,
                    createSideNavButton("Classes", String.valueOf(classCount), "classes".equals(currentView), () -> {
                        currentView = "classes";
                        refreshAll();
                    }),
                    createSideNavButton("Schedule Slots", String.valueOf(slotCount), "schedule".equals(currentView), () -> {
                        currentView = "schedule";
                        refreshAll();
                    }),
                    createSideNavButton("Topic Roadmap", String.valueOf(topicCount), "topics".equals(currentView), () -> {
                        currentView = "topics";
                        refreshAll();
                    }),
                    createSideNavButton("Mentees & Tokens", null, "mentees".equals(currentView), () -> {
                        currentView = "mentees";
                        refreshAll();
                    })
            );
        }
    }

    private Button createSideNavButton(String title, String badgeText, boolean active, Runnable onClick) {
        Button btn = new Button();
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add(active ? "side-link-active" : "side-link");

        Label text = new Label(title);
        text.setStyle(active
                ? "-fx-text-fill: #FFFFFF; -fx-font-weight: 700; -fx-font-size: 13.5px;"
                : "-fx-text-fill: #1246A2; -fx-font-weight: 600; -fx-font-size: 13.5px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox content = new HBox(8, text, spacer);
        content.setAlignment(Pos.CENTER_LEFT);
        if (badgeText != null) {
            Label badge = new Label(badgeText);
            badge.getStyleClass().add("side-badge");
            content.getChildren().add(badge);
        }

        btn.setGraphic(content);
        btn.setOnAction(e -> onClick.run());
        return btn;
    }

    private void renderWorkspace() {
        workspaceContainer.getChildren().clear();
        Account user = getCurrentUser();

        if (user == null || !user.isLoggedIn()) {
            refreshAll();
            return;
        }

        if (user instanceof Mentee mentee) {
            if ("bookings".equals(currentView)) {
                renderMenteeBookingsView(mentee);
            } else {
                renderMenteeScheduleView(mentee);
            }
        } else if (user instanceof Admin admin) {
            switch (currentView) {
                case "classes" -> renderAdminClassesView(admin);
                case "topics" -> renderAdminTopicsView(admin);
                case "mentees" -> renderAdminMenteesView(admin);
                default -> renderAdminScheduleView(admin);
            }
        }
    }

    private HBox createHeroHeader(String title, String subtitle, Button actionBtn) {
        Label h1 = new Label(title);
        h1.getStyleClass().add("h1");

        Label sub = new Label(subtitle);
        sub.getStyleClass().add("subtitle");
        sub.setWrapText(true);

        VBox textCol = new VBox(4, h1, sub);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        HBox hero = new HBox(16, textCol);
        hero.setAlignment(Pos.BOTTOM_LEFT);
        hero.getStyleClass().add("hero-bar");
        if (actionBtn != null) {
            hero.getChildren().add(actionBtn);
        }
        return hero;
    }

    private void renderMenteeScheduleView(Mentee mentee) {
        workspaceContainer.setSpacing(20);
        workspaceContainer.getChildren().add(createHeroHeader(
                "Book Mentoring Schedule",
                "Choose a class, pick an available date on the calendar, and progress step by step through each topic.",
                null
        ));

        List<MentoringClass> activeClasses = service.getActiveClasses();
        if (!activeClasses.isEmpty()) {
            FlowPane classBar = new FlowPane(8, 8);
            for (MentoringClass cls : activeClasses) {
                Button pill = new Button(cls.getName());
                pill.getStyleClass().add(cls.getId().equals(selectedClassId) ? "class-pill-active" : "class-pill");
                pill.setOnAction(e -> {
                    selectedClassId = cls.getId();
                    selectedDate = null;
                    refreshAll();
                });
                classBar.getChildren().add(pill);
            }
            workspaceContainer.getChildren().add(classBar);
        }

        MentoringClass selectedClass = activeClasses.stream()
                .filter(c -> c.getId().equals(selectedClassId))
                .findFirst()
                .orElse(null);

        List<MentoringSlot> availableSlots = selectedClass != null
                ? service.getAvailableSlots(mentee.getId(), selectedClass.getId())
                : List.of();
        int tokensForClassMonth = selectedClass != null
                ? mentee.getTokenBalanceFor(selectedClass.getId(), calendarMonth)
                : 0;
        boolean monthUnlocked = tokensForClassMonth > 0;

        Set<LocalDate> bookedDates = getConfirmedBookedDates(mentee);
        List<YearMonth> unlockedMonths = selectedClass == null
                ? List.of()
                : mentee.getCourseMonthlyTokens().entrySet().stream()
                        .filter(e -> e.getKey().classId().equals(selectedClass.getId()) && e.getValue() > 0)
                        .map(e -> e.getKey().month())
                        .filter(ym -> !ym.isBefore(YearMonth.now()))
                        .sorted()
                        .toList();
        VBox calendarCard = buildCalendarCard(availableSlots, bookedDates, unlockedMonths, monthUnlocked);
        calendarCard.setMinWidth(350);
        calendarCard.setPrefWidth(385);
        calendarCard.setMaxWidth(405);

        VBox rightColumn = buildMenteeRightColumn(mentee, selectedClass, availableSlots, monthUnlocked);

        boolean wide = mainScene == null || mainScene.getWidth() >= 960;
        if (wide) {
            calendarCard.setMinWidth(340);
            calendarCard.setPrefWidth(380);
            calendarCard.setMaxWidth(400);
            HBox.setHgrow(rightColumn, Priority.ALWAYS);
            HBox twoCol = new HBox(24, calendarCard, rightColumn);
            twoCol.setAlignment(Pos.TOP_LEFT);
            workspaceContainer.getChildren().add(twoCol);
        } else {
            calendarCard.setMinWidth(0);
            calendarCard.setPrefWidth(Region.USE_COMPUTED_SIZE);
            calendarCard.setMaxWidth(Double.MAX_VALUE);
            VBox stacked = new VBox(20, calendarCard, rightColumn);
            workspaceContainer.getChildren().add(stacked);
        }
    }

    private Set<LocalDate> getConfirmedBookedDates(Mentee mentee) {
        return service.getMenteeBookings(mentee.getId()).stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED)
                .map(Booking::getSessionDate)
                .collect(Collectors.toSet());
    }

    private VBox buildCalendarCard(
            List<MentoringSlot> availableSlots,
            Set<LocalDate> bookedDates,
            List<YearMonth> unlockedMonths,
            boolean monthUnlocked
    ) {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface");

        Label monthTitle = new Label(calendarMonth.format(MONTH_LONG_FMT));
        monthTitle.getStyleClass().add("h2");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        int currentIdx = unlockedMonths.indexOf(calendarMonth);
        boolean canPrev = currentIdx > 0;
        boolean canNext = currentIdx >= 0 && currentIdx < unlockedMonths.size() - 1;

        Button prevBtn = new Button("\u2190");
        prevBtn.getStyleClass().add("cal-arrow");
        prevBtn.setDisable(!canPrev);
        if (!canPrev) {
            prevBtn.setOpacity(0.32);
        }
        prevBtn.setOnAction(e -> {
            if (canPrev) {
                calendarMonth = unlockedMonths.get(currentIdx - 1);
                selectedDate = null;
                refreshAll();
            }
        });

        Button nextBtn = new Button("\u2192");
        nextBtn.getStyleClass().add("cal-arrow");
        nextBtn.setDisable(!canNext);
        if (!canNext) {
            nextBtn.setOpacity(0.32);
        }
        nextBtn.setOnAction(e -> {
            if (canNext) {
                calendarMonth = unlockedMonths.get(currentIdx + 1);
                selectedDate = null;
                refreshAll();
            }
        });

        HBox calHeader = new HBox(6, monthTitle, spacer, prevBtn, nextBtn);
        calHeader.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(6);
        grid.setVgap(6);
        for (int i = 0; i < 7; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            grid.getColumnConstraints().add(cc);
        }

        String[] weekdays = {"SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"};
        for (int col = 0; col < 7; col++) {
            Label wd = new Label(weekdays[col]);
            wd.getStyleClass().add("cal-weekday");
            wd.setMaxWidth(Double.MAX_VALUE);
            grid.add(wd, col, 0);
        }

        Map<LocalDate, List<MentoringSlot>> slotsByDate = availableSlots.stream()
                .filter(s -> YearMonth.from(s.getDate()).equals(calendarMonth))
                .collect(Collectors.groupingBy(MentoringSlot::getDate));

        int firstDow = calendarMonth.atDay(1).getDayOfWeek().getValue() % 7;
        int daysInMonth = calendarMonth.lengthOfMonth();
        int row = 1;
        int col = firstDow;

        LocalDate today = LocalDate.now();
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = calendarMonth.atDay(day);
            List<MentoringSlot> daySlots = slotsByDate.getOrDefault(date, List.of());
            boolean hasSlots = !daySlots.isEmpty();
            boolean isPast = date.isBefore(today);
            boolean isBookedDay = bookedDates.contains(date);
            boolean canSelect = monthUnlocked && hasSlots && !isPast && !isBookedDay;
            boolean isSelected = canSelect && date.equals(selectedDate);

            VBox cellContent = new VBox(3);
            cellContent.setAlignment(Pos.CENTER);

            Label numLbl = new Label(String.valueOf(day));
            if (isSelected) {
                numLbl.getStyleClass().add("cal-day-num-selected");
            } else if (canSelect) {
                numLbl.getStyleClass().add("cal-day-num");
            } else {
                numLbl.getStyleClass().add("cal-day-num-muted");
            }
            cellContent.getChildren().add(numLbl);

            if (hasSlots && !isPast && !isBookedDay) {
                Circle dot = new Circle(3, Color.web("#BDE64E"));
                cellContent.getChildren().add(dot);
            }

            StackPane cell = new StackPane(cellContent);
            if (isSelected) {
                cell.getStyleClass().add("cal-day-selected");
            } else if (canSelect) {
                cell.getStyleClass().add("cal-day-avail");
                cell.setOnMouseClicked(e -> {
                    selectedDate = date;
                    refreshAll();
                });
            } else {
                cell.getStyleClass().add("cal-day");
                cell.setOpacity(0.38);
            }

            grid.add(cell, col, row);
            col++;
            if (col == 7) {
                col = 0;
                row++;
            }
        }

        HBox legend = new HBox(16,
                createLegendItem("#BDE64E", null, "Available"),
                createLegendItem("#1246A2", null, "Selected"),
                createLegendItem("#FFFFFF", "rgba(18,70,162,0.22)", "Locked / Empty")
        );
        legend.setPadding(new Insets(4, 0, 0, 0));

        card.getChildren().addAll(calHeader, grid, legend);
        return card;
    }

    private HBox createLegendItem(String fillHex, String strokeHex, String text) {
        Circle swatch = new Circle(4.5, Color.web(fillHex));
        if (strokeHex != null) {
            swatch.setStroke(Color.web(strokeHex));
            swatch.setStrokeWidth(1);
        }
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 600; -fx-text-fill: rgba(18, 70, 162, 0.78);");
        HBox item = new HBox(5, swatch, lbl);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private VBox buildMenteeRightColumn(
            Mentee mentee,
            MentoringClass selectedClass,
            List<MentoringSlot> availableSlots,
            boolean monthUnlocked
    ) {
        VBox rightCol = new VBox(16);
        if (selectedClass == null) {
            rightCol.getChildren().add(createEmptyCard("No active classes", "Check back when the mentor opens a class."));
            return rightCol;
        }

        List<MentoringTopic> classTopics = service.getTopicsByClass(selectedClass.getId());
        MentoringTopic nextTopic = service.getNextTopicForMentee(mentee.getId(), selectedClass.getId());

        VBox topicBanner = new VBox(6);
        topicBanner.getStyleClass().add("blue-card");
        if (nextTopic != null) {
            Label kicker = new Label(selectedClass.getName().toUpperCase()
                    + " · STEP " + nextTopic.getStepOrder() + " OF " + classTopics.size());
            kicker.getStyleClass().add("pill-lime");

            Label title = new Label(nextTopic.getTitle());
            title.getStyleClass().add("h2-white");
            title.setWrapText(true);

            Label desc = new Label(nextTopic.getDescription().isEmpty()
                    ? "Topics progress automatically in order with each booked session."
                    : nextTopic.getDescription());
            desc.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.86); -fx-font-size: 13px;");
            desc.setWrapText(true);

            topicBanner.getChildren().addAll(kicker, title, desc);
        } else {
            Label kicker = new Label(selectedClass.getName().toUpperCase() + " · COMPLETED");
            kicker.getStyleClass().add("pill-lime");

            Label title = new Label("All Steps Booked");
            title.getStyleClass().add("h2-white");

            Label desc = new Label("You have booked all " + classTopics.size()
                    + " steps in this class. Switch to another class above to continue learning.");
            desc.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.86); -fx-font-size: 13px;");
            desc.setWrapText(true);

            topicBanner.getChildren().addAll(kicker, title, desc);
        }
        rightCol.getChildren().add(topicBanner);

        if (!monthUnlocked) {
            VBox lockCard = new VBox(10);
            lockCard.getStyleClass().add("blue-card");

            Label lockTitle = new Label(selectedClass.getName() + " Locked for " + calendarMonth.format(MONTH_LONG_FMT));
            lockTitle.setStyle("-fx-font-family: 'Bricolage Grotesque'; -fx-font-size: 19px; -fx-font-weight: 700; -fx-text-fill: #BDE64E;");
            lockTitle.setWrapText(true);

            Label lockDesc = new Label("You have 0 tokens for " + selectedClass.getName() + " in "
                    + calendarMonth.format(MONTH_LONG_FMT)
                    + ". Tokens are scoped per class and month. Confirm your transfer with the Admin on WhatsApp to unlock this class and month.");
            lockDesc.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.9); -fx-font-size: 13px;");
            lockDesc.setWrapText(true);

            Button waBtn = new Button("Confirm via WhatsApp");
            waBtn.getStyleClass().add("btn-lime");
            waBtn.setOnAction(e -> openWhatsAppModal());

            lockCard.getChildren().addAll(lockTitle, lockDesc, waBtn);
            rightCol.getChildren().add(lockCard);
            return rightCol;
        }

        if (selectedDate == null) {
            rightCol.getChildren().add(createEmptyCard(
                    "Select a date on the calendar",
                    "Highlighted dates have available slots for " + selectedClass.getName()
                            + " in " + calendarMonth.format(MONTH_LONG_FMT) + "."
            ));
            return rightCol;
        }

        List<MentoringSlot> daySlots = availableSlots.stream()
                .filter(s -> s.getDate().equals(selectedDate))
                .toList();

        boolean alreadyBookedToday = service.getMenteeBookings(mentee.getId()).stream()
                .anyMatch(b -> b.getStatus() == BookingStatus.CONFIRMED && b.getSessionDate().equals(selectedDate));
        boolean canBookStep = classTopics.isEmpty() || nextTopic != null;

        VBox slotsPanel = new VBox(12);
        slotsPanel.getStyleClass().add("surface");

        Label dateHeading = new Label(selectedDate.format(DATE_LONG_FMT));
        dateHeading.getStyleClass().add("h2");

        Label hint = new Label(alreadyBookedToday
                ? "You already have 1 confirmed session on this date (max 1 session/day)."
                : "Pick an open mentor time slot for your next topic step.");
        hint.getStyleClass().add("subtitle");
        hint.setWrapText(true);

        VBox slotsList = new VBox(10);
        if (daySlots.isEmpty()) {
            slotsList.getChildren().add(createEmptyCard("No available times", "Choose another highlighted date on the calendar."));
        } else {
            for (MentoringSlot slot : daySlots) {
                HBox row = new HBox(14);
                row.getStyleClass().add("surface-white");
                row.setAlignment(Pos.CENTER_LEFT);

                Label timePill = new Label(slot.getStartTime().format(TIME_FMT) + " - " + slot.getEndTime().format(TIME_FMT));
                timePill.getStyleClass().add("pill-lime");

                Label mentorLbl = new Label(slot.getMentorName());
                mentorLbl.setStyle("-fx-font-family: 'Bricolage Grotesque'; -fx-font-weight: 700; -fx-font-size: 15px; -fx-text-fill: #1246A2;");

                Label topicLbl = new Label(nextTopic != null
                        ? "Step " + nextTopic.getStepOrder() + ": " + nextTopic.getTitle()
                        : "Mentoring Session");
                topicLbl.getStyleClass().add("subtitle");

                VBox left = new VBox(4, timePill, mentorLbl, topicLbl);
                HBox.setHgrow(left, Priority.ALWAYS);

                Button bookBtn = new Button(nextTopic != null ? "Book Step " + nextTopic.getStepOrder() : "Book Slot");
                bookBtn.getStyleClass().add("btn-primary");
                bookBtn.setDisable(!canBookStep);
                bookBtn.setOnAction(e -> openConfirmBookingModal(mentee, selectedClass, slot, nextTopic));

                row.getChildren().addAll(left, bookBtn);
                slotsList.getChildren().add(row);
            }
        }

        slotsPanel.getChildren().addAll(dateHeading, hint, slotsList);
        rightCol.getChildren().add(slotsPanel);
        return rightCol;
    }

    private void renderMenteeBookingsView(Mentee mentee) {
        workspaceContainer.setSpacing(20);

        Button openCalBtn = new Button("Open Calendar");
        openCalBtn.getStyleClass().add("btn-lime");
        openCalBtn.setOnAction(e -> {
            currentView = "book";
            refreshAll();
        });

        workspaceContainer.getChildren().add(createHeroHeader(
                "My Bookings",
                "Track your topic progress and manage scheduled sessions. Cancelling refunds 1 token to that class and month.",
                openCalBtn
        ));

        List<Booking> bookings = service.getMenteeBookings(mentee.getId());
        Set<String> unlockedOrBookedClassIds = new LinkedHashSet<>();
        mentee.getCourseMonthlyTokens().forEach((k, v) -> {
            if (v > 0) {
                unlockedOrBookedClassIds.add(k.classId());
            }
        });
        for (Booking b : bookings) {
            if (!b.getClassId().isEmpty()) {
                unlockedOrBookedClassIds.add(b.getClassId());
            }
        }
        if (unlockedOrBookedClassIds.isEmpty() && selectedClassId != null) {
            unlockedOrBookedClassIds.add(selectedClassId);
        }

        for (String clsId : unlockedOrBookedClassIds) {
            MentoringClass cls = service.findClassOrNull(clsId);
            List<MentoringTopic> clsTopics = service.getTopicsByClass(clsId);
            if (cls == null || clsTopics.isEmpty()) {
                continue;
            }
            int completed = service.getConfirmedBookingCount(mentee.getId(), clsId);

            Label rmTitle = new Label(cls.getName() + " Progress");
            rmTitle.setStyle("-fx-font-weight: 700; -fx-font-size: 13.5px; -fx-text-fill: #1246A2;");

            FlowPane roadmapPane = new FlowPane(10, 10);
            for (int i = 0; i < clsTopics.size(); i++) {
                MentoringTopic topic = clsTopics.get(i);
                boolean isDone = i < completed;
                boolean isNext = i == completed;

                VBox stepCard = new VBox(4);
                stepCard.setPrefWidth(220);
                stepCard.setPadding(new Insets(14, 16, 14, 16));
                if (isDone) {
                    stepCard.setStyle("-fx-background-color: #1246A2; -fx-background-radius: 10;");
                } else if (isNext) {
                    stepCard.setStyle("-fx-background-color: #BDE64E; -fx-background-radius: 10;");
                } else {
                    stepCard.setStyle("-fx-background-color: #F6F8FB; -fx-background-radius: 10;");
                }

                String statusText = isDone
                        ? "STEP " + topic.getStepOrder() + " · BOOKED"
                        : (isNext ? "STEP " + topic.getStepOrder() + " · NEXT" : "STEP " + topic.getStepOrder());
                Label stepLbl = new Label(statusText);
                stepLbl.setStyle(isDone
                        ? "-fx-font-size: 10.5px; -fx-font-weight: 800; -fx-text-fill: rgba(255,255,255,0.82);"
                        : "-fx-font-size: 10.5px; -fx-font-weight: 800; -fx-text-fill: rgba(18,70,162,0.75);");

                Label titleLbl = new Label(topic.getTitle());
                titleLbl.setWrapText(true);
                titleLbl.setStyle(isDone
                        ? "-fx-font-family: 'Bricolage Grotesque'; -fx-font-weight: 700; -fx-font-size: 14px; -fx-text-fill: #FFFFFF;"
                        : "-fx-font-family: 'Bricolage Grotesque'; -fx-font-weight: 700; -fx-font-size: 14px; -fx-text-fill: #1246A2;");

                stepCard.getChildren().addAll(stepLbl, titleLbl);
                roadmapPane.getChildren().add(stepCard);
            }

            VBox rmSection = new VBox(8, rmTitle, roadmapPane);
            workspaceContainer.getChildren().add(rmSection);
        }

        VBox bookingsList = new VBox(10);
        if (bookings.isEmpty()) {
            bookingsList.getChildren().add(createEmptyCard(
                    "No bookings yet",
                    "Pick an available date on the calendar to start Step 1."
            ));
        } else {
            for (Booking b : bookings) {
                HBox card = new HBox(14);
                card.getStyleClass().add("surface");
                card.setAlignment(Pos.CENTER_LEFT);
                card.setPadding(new Insets(14, 18, 14, 18));

                VBox dateBadge = new VBox(0);
                dateBadge.getStyleClass().add("date-badge");
                Label dLbl = new Label(String.format("%02d", b.getSessionDate().getDayOfMonth()));
                dLbl.getStyleClass().add("date-badge-day");
                Label mLbl = new Label(b.getSessionDate().format(MONTH_CODE_FMT).toUpperCase());
                mLbl.getStyleClass().add("date-badge-month");
                dateBadge.getChildren().addAll(dLbl, mLbl);

                String stepPrefix = b.getStepOrder() > 0 ? "Step " + b.getStepOrder() + " · " : "";
                Label topicLbl = new Label(stepPrefix + b.getTopic());
                topicLbl.setStyle("-fx-font-family: 'Bricolage Grotesque'; -fx-font-weight: 700; -fx-font-size: 15px; -fx-text-fill: #1246A2;");

                String classPrefix = b.getClassName().isEmpty() ? "" : b.getClassName() + " · ";
                Label metaLbl = new Label(classPrefix + b.getMentorName() + " · "
                        + b.getStartTime().format(TIME_FMT) + " - " + b.getEndTime().format(TIME_FMT));
                metaLbl.getStyleClass().add("subtitle");

                VBox infoBox = new VBox(3, topicLbl, metaLbl);
                HBox.setHgrow(infoBox, Priority.ALWAYS);

                boolean confirmed = b.getStatus() == BookingStatus.CONFIRMED;
                Label statusPill = new Label(confirmed ? "Confirmed" : "Cancelled");
                statusPill.getStyleClass().add(confirmed ? "pill-lime" : "pill-white");

                HBox rightBox = new HBox(10, statusPill);
                rightBox.setAlignment(Pos.CENTER_RIGHT);

                if (confirmed) {
                    Button cancelBtn = new Button("Cancel");
                    cancelBtn.getStyleClass().add("btn-outline");
                    cancelBtn.setOnAction(e -> openConfirmActionModal(
                            "Cancel Booking",
                            "Cancel \"" + b.getTopic() + "\" on " + b.getSessionDate().format(DATE_LONG_FMT) + "? 1 token will be refunded.",
                            "Confirm Cancel",
                            () -> {
                                try {
                                    service.cancelBooking(mentee.getId(), b.getId());
                                    showToast("Booking cancelled. 1 token refunded.");
                                    refreshAll();
                                } catch (RuntimeException ex) {
                                    showToast(ex.getMessage());
                                }
                            }
                    ));
                    rightBox.getChildren().add(cancelBtn);
                }

                card.getChildren().addAll(dateBadge, infoBox, rightBox);
                bookingsList.getChildren().add(card);
            }
        }
        workspaceContainer.getChildren().add(bookingsList);
    }

    private void renderAdminClassesView(Admin admin) {
        workspaceContainer.setSpacing(20);

        Button addBtn = new Button("+ Add Class");
        addBtn.getStyleClass().add("btn-lime");
        addBtn.setOnAction(e -> openCreateClassModal(admin));

        workspaceContainer.getChildren().add(createHeroHeader(
                "Mentoring Classes",
                "Open multiple mentoring tracks alongside Figma, each with its own step-by-step topic roadmap and token quota.",
                addBtn
        ));

        List<MentoringClass> classes = service.getAllClasses();
        if (classes.isEmpty()) {
            workspaceContainer.getChildren().add(createEmptyCard("No classes yet", "Create your first mentoring class."));
            return;
        }

        FlowPane grid = new FlowPane(14, 14);
        for (MentoringClass cls : classes) {
            VBox card = new VBox(12);
            card.getStyleClass().add("surface");
            card.setPrefWidth(290);

            Label statusPill = new Label(cls.isActive() ? "Active" : "Paused");
            statusPill.getStyleClass().add(cls.isActive() ? "pill-lime" : "pill-white");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label mentorLbl = new Label(cls.getDefaultMentor());
            mentorLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: rgba(18,70,162,0.72);");
            HBox top = new HBox(8, statusPill, sp, mentorLbl);
            top.setAlignment(Pos.CENTER_LEFT);

            Label nameLbl = new Label(cls.getName());
            nameLbl.getStyleClass().add("h2");
            nameLbl.setWrapText(true);

            Label descLbl = new Label(cls.getDescription().isEmpty() ? "No description provided." : cls.getDescription());
            descLbl.getStyleClass().add("subtitle");
            descLbl.setWrapText(true);

            Button toggleBtn = new Button(cls.isActive() ? "Pause Class" : "Activate Class");
            toggleBtn.getStyleClass().add("btn-outline");
            toggleBtn.setOnAction(e -> {
                service.updateClass(admin.getId(), cls.getId(), null, null, null, !cls.isActive());
                showToast(cls.isActive() ? "Class activated." : "Class paused.");
                refreshAll();
            });

            Button delBtn = new Button("Delete");
            delBtn.getStyleClass().add("btn-outline");
            delBtn.setOnAction(e -> openConfirmActionModal(
                    "Delete Class",
                    "Delete \"" + cls.getName() + "\" and all its topics and unbooked slots? This cannot be undone.",
                    "Delete Class",
                    () -> {
                        try {
                            service.deleteClass(admin.getId(), cls.getId());
                            showToast("Class deleted.");
                            refreshAll();
                        } catch (RuntimeException ex) {
                            showToast(ex.getMessage());
                        }
                    }
            ));

            HBox actions = new HBox(8, toggleBtn, delBtn);
            card.getChildren().addAll(top, nameLbl, descLbl, actions);
            grid.getChildren().add(card);
        }
        workspaceContainer.getChildren().add(grid);
    }

    private void renderAdminScheduleView(Admin admin) {
        workspaceContainer.setSpacing(20);

        Button addSlotBtn = new Button("+ Add Date Slot");
        addSlotBtn.getStyleClass().add("btn-lime");
        addSlotBtn.setOnAction(e -> openCreateSlotModal(admin));

        workspaceContainer.getChildren().add(createHeroHeader(
                "Schedule Slots",
                "Set open mentor dates and times per class. Topics are assigned sequentially from each class roadmap.",
                addSlotBtn
        ));

        List<MentoringSlot> allSlots = service.getAllSlots(admin.getId());
        long availCount = allSlots.stream().filter(s -> s.getStatus() == SlotStatus.AVAILABLE).count();
        long bookedCount = allSlots.stream().filter(s -> s.getStatus() == SlotStatus.BOOKED).count();
        long pausedCount = allSlots.stream().filter(s -> s.getStatus() == SlotStatus.UNAVAILABLE).count();

        FlowPane kpiRow = new FlowPane(12, 12,
                createKpiCard("AVAILABLE DATES", String.valueOf(availCount)),
                createKpiCard("BOOKED SESSIONS", String.valueOf(bookedCount)),
                createKpiCard("PAUSED SLOTS", String.valueOf(pausedCount))
        );
        workspaceContainer.getChildren().add(kpiRow);

        VBox table = new VBox();
        table.setStyle("-fx-background-radius: 14; -fx-background-color: #F6F8FB;");

        HBox header = createTableHeader(
                new TableCol("DATE & TIME", 230),
                new TableCol("CLASS", 180),
                new TableCol("MENTOR", 130),
                new TableCol("STATUS", 110),
                new TableCol("MENTEE", 120),
                new TableCol("ACTIONS", 160)
        );
        table.getChildren().add(header);

        if (allSlots.isEmpty()) {
            table.getChildren().add(createEmptyTableRow("No schedule slots created yet."));
        } else {
            for (MentoringSlot slot : allSlots) {
                MentoringClass cls = service.findClassOrNull(slot.getClassId());
                String className = cls != null ? cls.getName() : "-";

                Label dateLbl = new Label(slot.getDate().format(DATE_LONG_FMT));
                dateLbl.setStyle("-fx-font-weight: 700; -fx-text-fill: #1246A2;");
                Label timeLbl = new Label(slot.getStartTime().format(TIME_FMT) + " - " + slot.getEndTime().format(TIME_FMT));
                timeLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(18,70,162,0.72);");
                VBox dtBox = new VBox(2, dateLbl, timeLbl);

                Label clsLbl = new Label(className);
                clsLbl.setStyle("-fx-font-weight: 700; -fx-text-fill: #1246A2;");
                clsLbl.setWrapText(true);

                Label mentorLbl = new Label(slot.getMentorName());

                Label statusPill = new Label(slot.getStatus().name());
                statusPill.getStyleClass().add(slot.getStatus() == SlotStatus.AVAILABLE
                        ? "pill-lime"
                        : (slot.getStatus() == SlotStatus.BOOKED ? "pill-blue" : "pill-white"));

                String menteeName = slot.getBookedByMenteeId() != null
                        ? findAccountName(slot.getBookedByMenteeId())
                        : "\u2014";
                Label menteeLbl = new Label(menteeName);

                HBox actions = new HBox(6);
                if (slot.getStatus() != SlotStatus.BOOKED) {
                    SlotStatus nextStatus = slot.getStatus() == SlotStatus.AVAILABLE
                            ? SlotStatus.UNAVAILABLE
                            : SlotStatus.AVAILABLE;
                    Button toggleBtn = new Button(slot.getStatus() == SlotStatus.AVAILABLE ? "Pause" : "Open");
                    toggleBtn.getStyleClass().add("btn-outline");
                    toggleBtn.setOnAction(e -> {
                        service.updateSlot(admin.getId(), slot.getId(), null, null, null, null, null, nextStatus);
                        showToast("Slot status updated.");
                        refreshAll();
                    });

                    Button delBtn = new Button("Delete");
                    delBtn.getStyleClass().add("btn-outline");
                    delBtn.setOnAction(e -> openConfirmActionModal(
                            "Delete Schedule Slot",
                            "Delete slot on " + slot.getDate().format(DATE_LONG_FMT) + " ("
                                    + slot.getStartTime().format(TIME_FMT) + " - " + slot.getEndTime().format(TIME_FMT) + ")?",
                            "Delete Slot",
                            () -> {
                                try {
                                    service.deleteSlot(admin.getId(), slot.getId());
                                    showToast("Slot deleted.");
                                    refreshAll();
                                } catch (RuntimeException ex) {
                                    showToast(ex.getMessage());
                                }
                            }
                    ));
                    actions.getChildren().addAll(toggleBtn, delBtn);
                } else {
                    Label bookedText = new Label("Booked");
                    bookedText.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(18,70,162,0.65);");
                    actions.getChildren().add(bookedText);
                }

                table.getChildren().add(createTableRow(
                        new TableCell(dtBox, 230),
                        new TableCell(clsLbl, 180),
                        new TableCell(mentorLbl, 130),
                        new TableCell(statusPill, 110),
                        new TableCell(menteeLbl, 120),
                        new TableCell(actions, 160)
                ));
            }
        }
        workspaceContainer.getChildren().add(wrapTable(table));
    }

    private void renderAdminTopicsView(Admin admin) {
        workspaceContainer.setSpacing(20);

        Button addBtn = new Button("+ Add Topic Step");
        addBtn.getStyleClass().add("btn-lime");
        addBtn.setOnAction(e -> openCreateTopicModal(admin));

        workspaceContainer.getChildren().add(createHeroHeader(
                "Topic Roadmap",
                "Configure ordered topics per class. A mentee's first booking in a class receives Step 1, the second receives Step 2, and so on.",
                addBtn
        ));

        List<MentoringClass> classes = service.getAllClasses();
        if (!classes.isEmpty()) {
            FlowPane classBar = new FlowPane(8, 8);
            for (MentoringClass cls : classes) {
                Button pill = new Button(cls.getName());
                pill.getStyleClass().add(cls.getId().equals(adminTopicClassId) ? "class-pill-active" : "class-pill");
                pill.setOnAction(e -> {
                    adminTopicClassId = cls.getId();
                    refreshAll();
                });
                classBar.getChildren().add(pill);
            }
            workspaceContainer.getChildren().add(classBar);
        }

        List<MentoringTopic> topics = adminTopicClassId != null
                ? service.getTopicsByClass(adminTopicClassId)
                : List.of();

        VBox table = new VBox();
        table.setStyle("-fx-background-radius: 14; -fx-background-color: #F6F8FB;");
        table.getChildren().add(createTableHeader(
                new TableCol("STEP", 100),
                new TableCol("TOPIC & DESCRIPTION", 540),
                new TableCol("ACTIONS", 220)
        ));

        if (topics.isEmpty()) {
            table.getChildren().add(createEmptyTableRow("No topic steps for this class yet."));
        } else {
            for (int i = 0; i < topics.size(); i++) {
                MentoringTopic topic = topics.get(i);
                Label stepPill = new Label("Step " + topic.getStepOrder());
                stepPill.getStyleClass().add("pill-lime");

                Label titleLbl = new Label(topic.getTitle());
                titleLbl.setStyle("-fx-font-weight: 700; -fx-text-fill: #1246A2;");
                Label descLbl = new Label(topic.getDescription());
                descLbl.getStyleClass().add("subtitle");
                descLbl.setWrapText(true);
                VBox topicBox = new VBox(2, titleLbl, descLbl);

                Button upBtn = new Button("Up");
                upBtn.getStyleClass().add("btn-outline");
                upBtn.setDisable(i == 0);
                upBtn.setOnAction(e -> {
                    service.updateTopic(admin.getId(), topic.getId(), null, null, "UP");
                    showToast("Topic order updated.");
                    refreshAll();
                });

                Button downBtn = new Button("Down");
                downBtn.getStyleClass().add("btn-outline");
                downBtn.setDisable(i == topics.size() - 1);
                downBtn.setOnAction(e -> {
                    service.updateTopic(admin.getId(), topic.getId(), null, null, "DOWN");
                    showToast("Topic order updated.");
                    refreshAll();
                });

                Button delBtn = new Button("Delete");
                delBtn.getStyleClass().add("btn-outline");
                delBtn.setOnAction(e -> openConfirmActionModal(
                        "Delete Topic Step",
                        "Remove Step " + topic.getStepOrder() + ": \"" + topic.getTitle() + "\" from the roadmap?",
                        "Delete Step",
                        () -> {
                            try {
                                service.deleteTopic(admin.getId(), topic.getId());
                                showToast("Topic removed.");
                                refreshAll();
                            } catch (RuntimeException ex) {
                                showToast(ex.getMessage());
                            }
                        }
                ));

                HBox actions = new HBox(6, upBtn, downBtn, delBtn);
                table.getChildren().add(createTableRow(
                        new TableCell(stepPill, 100),
                        new TableCell(topicBox, 540),
                        new TableCell(actions, 220)
                ));
            }
        }
        workspaceContainer.getChildren().add(wrapTable(table));
    }

    private void renderAdminMenteesView(Admin admin) {
        workspaceContainer.setSpacing(20);

        Button addAccountBtn = new Button("+ Add Account");
        addAccountBtn.getStyleClass().add("btn-lime");
        addAccountBtn.setOnAction(e -> openAddAccountModal(admin));

        workspaceContainer.getChildren().add(createHeroHeader(
                "Mentees & Course Tokens",
                "Add new accounts, verify WhatsApp transfer receipts, and assign tokens for a specific class and month.",
                addAccountBtn
        ));

        List<Mentee> mentees = service.getAllAccounts().stream()
                .filter(Mentee.class::isInstance)
                .map(Mentee.class::cast)
                .toList();

        VBox menteeTable = new VBox();
        menteeTable.setStyle("-fx-background-radius: 14; -fx-background-color: #F6F8FB;");
        menteeTable.getChildren().add(createTableHeader(
                new TableCol("MENTEE", 210),
                new TableCol("WHATSAPP", 125),
                new TableCol("STATUS", 105),
                new TableCol("ACTIVE COURSE & MONTH TOKENS", 310),
                new TableCol("ACTION", 150)
        ));

        for (Mentee m : mentees) {
            Label nameLbl = new Label(m.getFullName());
            nameLbl.setStyle("-fx-font-weight: 700; -fx-text-fill: #1246A2;");
            Label emailLbl = new Label(m.getEmail());
            emailLbl.getStyleClass().add("subtitle");
            VBox menteeBox = new VBox(2, nameLbl, emailLbl);

            Label waLbl = new Label(m.getWhatsappNumber());

            Label statusPill = new Label(m.isLoggedIn() ? "Signed in" : "Offline");
            statusPill.getStyleClass().add(m.isLoggedIn() ? "pill-lime" : "pill-white");

            FlowPane tokenTags = new FlowPane(6, 6);
            m.getCourseMonthlyTokens().forEach((key, count) -> {
                if (count > 0) {
                    MentoringClass cls = service.findClassOrNull(key.classId());
                    String clsName = cls != null ? cls.getName() : key.classId();
                    Label tag = new Label(clsName + " · " + key.month().format(MONTH_SHORT_FMT) + ": " + count);
                    tag.getStyleClass().add("pill-lime");
                    tokenTags.getChildren().add(tag);
                }
            });
            if (tokenTags.getChildren().isEmpty()) {
                Label none = new Label("No active tokens");
                none.setStyle("-fx-text-fill: rgba(18,70,162,0.58);");
                tokenTags.getChildren().add(none);
            }

            Node actionNode;
            if (m.isLoggedIn()) {
                Button grantBtn = new Button("Grant Tokens");
                grantBtn.getStyleClass().add("btn-primary");
                grantBtn.setOnAction(e -> openGrantTokensModal(admin, m));
                actionNode = grantBtn;
            } else {
                Label offlineNote = new Label("Mentee must sign in first");
                offlineNote.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(18,70,162,0.62);");
                actionNode = offlineNote;
            }

            menteeTable.getChildren().add(createTableRow(
                    new TableCell(menteeBox, 210),
                    new TableCell(waLbl, 125),
                    new TableCell(statusPill, 105),
                    new TableCell(tokenTags, 310),
                    new TableCell(actionNode, 150)
            ));
        }

        Label historyHeading = new Label("Token Grant History");
        historyHeading.getStyleClass().add("h2");

        List<TokenGrantRecord> history = new ArrayList<>(service.getTokenGrantHistory(admin.getId()));
        history.sort(Comparator.comparing(TokenGrantRecord::getGrantedAt).reversed());

        VBox historyTable = new VBox();
        historyTable.setStyle("-fx-background-radius: 14; -fx-background-color: #F6F8FB;");
        historyTable.getChildren().add(createTableHeader(
                new TableCol("MENTEE", 170),
                new TableCol("CLASS", 200),
                new TableCol("TOKENS", 85),
                new TableCol("MONTH", 115),
                new TableCol("WHATSAPP NOTE", 230)
        ));

        if (history.isEmpty()) {
            historyTable.getChildren().add(createEmptyTableRow("No tokens granted yet."));
        } else {
            for (TokenGrantRecord rec : history) {
                Label mName = new Label(findAccountName(rec.getMenteeId()));
                mName.setStyle("-fx-font-weight: 700; -fx-text-fill: #1246A2;");
                Label cName = new Label(rec.getClassName());
                Label amt = new Label("+" + rec.getAmount());
                amt.setStyle("-fx-font-weight: 700;");
                Label monthPill = new Label(rec.getTargetMonth().format(MONTH_SHORT_FMT));
                monthPill.getStyleClass().add("pill-blue");
                Label note = new Label(rec.getWhatsappProofNote());
                note.setWrapText(true);

                historyTable.getChildren().add(createTableRow(
                        new TableCell(mName, 170),
                        new TableCell(cName, 200),
                        new TableCell(amt, 85),
                        new TableCell(monthPill, 115),
                        new TableCell(note, 230)
                ));
            }
        }

        workspaceContainer.getChildren().addAll(wrapTable(menteeTable), historyHeading, wrapTable(historyTable));
    }

    private ScrollPane wrapTable(VBox table) {
        ScrollPane sp = new ScrollPane(table);
        sp.setFitToWidth(true);
        sp.setFitToHeight(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("workspace-scroll");
        return sp;
    }

    private VBox createKpiCard(String label, String value) {
        VBox card = new VBox(2);
        card.getStyleClass().add("surface");
        card.setPrefWidth(210);
        card.setMinWidth(170);

        Label k = new Label(label);
        k.getStyleClass().add("kpi-label");
        Label v = new Label(value);
        v.getStyleClass().add("kpi-val");

        card.getChildren().addAll(k, v);
        return card;
    }

    private VBox createEmptyCard(String title, String message) {
        VBox box = new VBox(4);
        box.getStyleClass().add("surface");
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(30, 20, 30, 20));

        Label t = new Label(title);
        t.getStyleClass().add("h2");
        Label m = new Label(message);
        m.getStyleClass().add("subtitle");
        m.setWrapText(true);

        box.getChildren().addAll(t, m);
        return box;
    }

    private record TableCol(String title, double width) {
    }

    private record TableCell(Node node, double width) {
    }

    private HBox createTableHeader(TableCol... cols) {
        HBox row = new HBox(10);
        row.getStyleClass().add("table-header");
        for (TableCol col : cols) {
            Label lbl = new Label(col.title());
            lbl.getStyleClass().add("table-th");
            lbl.setMinWidth(col.width());
            lbl.setPrefWidth(col.width());
            row.getChildren().add(lbl);
        }
        return row;
    }

    private HBox createTableRow(TableCell... cells) {
        HBox row = new HBox(10);
        row.getStyleClass().add("table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        for (TableCell cell : cells) {
            StackPane wrapper = new StackPane(cell.node());
            wrapper.setAlignment(Pos.CENTER_LEFT);
            wrapper.setMinWidth(cell.width());
            wrapper.setPrefWidth(cell.width());
            wrapper.setMaxWidth(cell.width());
            row.getChildren().add(wrapper);
        }
        return row;
    }

    private HBox createEmptyTableRow(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("subtitle");
        HBox row = new HBox(lbl);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(26));
        return row;
    }

    private void showModal(String title, Node body, Node footer) {
        VBox modal = new VBox();
        modal.getStyleClass().add("modal-box");
        modal.setMaxWidth(450);
        modal.setMaxHeight(Region.USE_PREF_SIZE);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("h2-white");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button closeBtn = new Button("\u00D7");
        closeBtn.setStyle("-fx-background-color: rgba(255,255,255,0.14); -fx-text-fill: #FFFFFF; -fx-background-radius: 999; -fx-min-width: 30; -fx-min-height: 30; -fx-font-size: 16px; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> closeModal());

        HBox head = new HBox(10, titleLbl, sp, closeBtn);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("modal-head");

        VBox bodyWrap = new VBox(12, body);
        bodyWrap.setPadding(new Insets(20));

        modal.getChildren().addAll(head, bodyWrap);
        if (footer != null) {
            HBox footWrap = new HBox(8, footer);
            footWrap.setAlignment(Pos.CENTER_RIGHT);
            footWrap.getStyleClass().add("modal-foot");
            modal.getChildren().add(footWrap);
        }

        modalOverlay.getChildren().setAll(modal);
        modalOverlay.setVisible(true);
        modalOverlay.setManaged(true);
    }

    private void closeModal() {
        modalOverlay.setVisible(false);
        modalOverlay.setManaged(false);
        modalOverlay.getChildren().clear();
    }

    private void openConfirmBookingModal(
            Mentee mentee,
            MentoringClass cls,
            MentoringSlot slot,
            MentoringTopic nextTopic
    ) {
        YearMonth slotMonth = YearMonth.from(slot.getDate());
        int remaining = Math.max(0, mentee.getTokenBalanceFor(cls.getId(), slotMonth) - 1);

        Label topicLbl = new Label(nextTopic != null
                ? "Step " + nextTopic.getStepOrder() + ": " + nextTopic.getTitle()
                : slot.getTopic());
        topicLbl.getStyleClass().add("h2");
        topicLbl.setWrapText(true);

        Label clsLbl = new Label("Class: " + cls.getName());
        Label mentorLbl = new Label("Mentor: " + slot.getMentorName());
        Label dateLbl = new Label("Schedule: " + slot.getDate().format(DATE_LONG_FMT)
                + " (" + slot.getStartTime().format(TIME_FMT) + " - " + slot.getEndTime().format(TIME_FMT) + ")");
        Label costLbl = new Label("Token usage: 1 token for " + cls.getName()
                + " (" + slotMonth.format(MONTH_SHORT_FMT) + ") \u2014 " + remaining + " left");

        Label alertLbl = new Label();
        alertLbl.getStyleClass().add("inline-alert");
        alertLbl.setWrapText(true);
        alertLbl.setVisible(false);
        alertLbl.setManaged(false);

        VBox body = new VBox(6, topicLbl, clsLbl, mentorLbl, dateLbl, costLbl, alertLbl);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button confirmBtn = new Button("Confirm Booking (1 Token)");
        confirmBtn.getStyleClass().add("btn-lime");
        confirmBtn.setOnAction(e -> {
            try {
                Booking booking = service.bookSlot(mentee.getId(), slot.getId());
                closeModal();
                showToast("Booked Step " + booking.getStepOrder() + ": " + booking.getTopic());
                refreshAll();
            } catch (RuntimeException ex) {
                alertLbl.setText(ex.getMessage());
                alertLbl.setVisible(true);
                alertLbl.setManaged(true);
            }
        });

        HBox foot = new HBox(8, cancelBtn, confirmBtn);
        showModal("Confirm Mentoring Session", body, foot);
    }

    private void openWhatsAppModal() {
        Account user = getCurrentUser();
        MentoringClass cls = service.findClassOrNull(selectedClassId);
        String name = user != null ? user.getFullName() : "Mentee";
        String uname = user != null ? user.getUsername() : "username";
        String clsName = cls != null ? cls.getName() : "mentoring class";

        Label intro = new Label("Payments are processed externally via bank transfer and verified on WhatsApp by the foreal.dsgn Admin. Tokens are granted for a specific class and month.");
        intro.setWrapText(true);

        String message = "Hi foreal.dsgn Admin, I am " + name + " (@" + uname + "). "
                + "I have transferred for \"" + clsName + "\" tokens in " + calendarMonth.format(MONTH_LONG_FMT)
                + ". Here is my payment receipt.";

        TextArea preview = new TextArea(message);
        preview.setEditable(false);
        preview.setWrapText(true);
        preview.setPrefRowCount(4);
        preview.getStyleClass().add("input-field");

        VBox body = new VBox(10, intro, preview);

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("btn-soft");
        closeBtn.setOnAction(e -> closeModal());

        Button copyBtn = new Button("Copy Message");
        copyBtn.getStyleClass().add("btn-lime");
        copyBtn.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(message);
            Clipboard.getSystemClipboard().setContent(content);
            showToast("WhatsApp message copied.");
        });

        showModal("Top Up Token via WhatsApp", body, new HBox(8, closeBtn, copyBtn));
    }

    private void openCreateClassModal(Admin admin) {
        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Motion & 3D Design");
        nameField.getStyleClass().add("input-field");

        TextField mentorField = new TextField();
        mentorField.setPromptText("e.g. Mentor Arya");
        mentorField.getStyleClass().add("input-field");

        TextField descField = new TextField();
        descField.setPromptText("Short overview of this mentoring track");
        descField.getStyleClass().add("input-field");

        Label alertLbl = createHiddenAlert();

        VBox body = new VBox(10,
                createLabeledField("Class name", nameField),
                createLabeledField("Default mentor", mentorField),
                createLabeledField("Description", descField),
                alertLbl
        );

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button createBtn = new Button("Create Class");
        createBtn.getStyleClass().add("btn-lime");
        createBtn.setOnAction(e -> {
            try {
                MentoringClass created = service.createClass(
                        admin.getId(),
                        nameField.getText(),
                        descField.getText(),
                        mentorField.getText()
                );
                adminTopicClassId = created.getId();
                closeModal();
                showToast("Class \"" + created.getName() + "\" created.");
                refreshAll();
            } catch (RuntimeException ex) {
                showAlert(alertLbl, ex.getMessage());
            }
        });

        showModal("Create Mentoring Class", body, new HBox(8, cancelBtn, createBtn));
    }

    private void openCreateSlotModal(Admin admin) {
        List<MentoringClass> classes = service.getAllClasses();
        ComboBox<MentoringClass> classCombo = createClassCombo(classes, selectedClassId);

        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
        datePicker.getStyleClass().add("input-field");
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBefore(LocalDate.now())) {
                    setDisable(true);
                    setStyle("-fx-opacity: 0.35;");
                }
            }
        });

        TextField startField = new TextField("10:00");
        startField.getStyleClass().add("input-field");

        TextField endField = new TextField("11:00");
        endField.getStyleClass().add("input-field");

        TextField mentorField = new TextField(classCombo.getValue() != null ? classCombo.getValue().getDefaultMentor() : "");
        mentorField.getStyleClass().add("input-field");

        classCombo.setOnAction(e -> {
            if (classCombo.getValue() != null) {
                mentorField.setText(classCombo.getValue().getDefaultMentor());
            }
        });

        HBox timeRow = new HBox(10,
                createLabeledField("Start time (HH:MM)", startField),
                createLabeledField("End time (HH:MM)", endField)
        );
        HBox.setHgrow(timeRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(timeRow.getChildren().get(1), Priority.ALWAYS);

        Label alertLbl = createHiddenAlert();

        VBox body = new VBox(10,
                createLabeledField("Class", classCombo),
                createLabeledField("Session date", datePicker),
                timeRow,
                createLabeledField("Mentor name", mentorField),
                alertLbl
        );

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button saveBtn = new Button("Publish Slot");
        saveBtn.getStyleClass().add("btn-lime");
        saveBtn.setOnAction(e -> {
            try {
                if (classCombo.getValue() == null) {
                    throw new IllegalArgumentException("Please create a class first");
                }
                if (datePicker.getValue() == null) {
                    throw new IllegalArgumentException("Please select a valid date");
                }
                LocalTime start;
                LocalTime end;
                try {
                    start = LocalTime.parse(startField.getText().trim());
                    end = LocalTime.parse(endField.getText().trim());
                } catch (java.time.format.DateTimeParseException ex) {
                    throw new IllegalArgumentException("Invalid time format. Use HH:MM (e.g. 10:00)");
                }
                service.createSlot(
                        admin.getId(),
                        classCombo.getValue().getId(),
                        datePicker.getValue(),
                        start,
                        end,
                        mentorField.getText(),
                        "Available Session"
                );
                closeModal();
                showToast("Schedule slot published.");
                refreshAll();
            } catch (RuntimeException ex) {
                showAlert(alertLbl, ex.getMessage() != null ? ex.getMessage() : "Could not create slot");
            }
        });

        showModal("Add Available Date & Time", body, new HBox(8, cancelBtn, saveBtn));
    }

    private void openCreateTopicModal(Admin admin) {
        List<MentoringClass> classes = service.getAllClasses();
        ComboBox<MentoringClass> classCombo = createClassCombo(classes, adminTopicClassId);

        TextField titleField = new TextField();
        titleField.setPromptText("e.g. Portfolio Review");
        titleField.getStyleClass().add("input-field");

        TextField descField = new TextField();
        descField.setPromptText("What will be covered in this step");
        descField.getStyleClass().add("input-field");

        Label alertLbl = createHiddenAlert();

        VBox body = new VBox(10,
                createLabeledField("Class", classCombo),
                createLabeledField("Topic title", titleField),
                createLabeledField("Short description", descField),
                alertLbl
        );

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button addBtn = new Button("Add Step");
        addBtn.getStyleClass().add("btn-lime");
        addBtn.setOnAction(e -> {
            try {
                if (classCombo.getValue() == null) {
                    throw new IllegalArgumentException("Please select a class");
                }
                adminTopicClassId = classCombo.getValue().getId();
                service.addTopic(admin.getId(), adminTopicClassId, titleField.getText(), descField.getText());
                closeModal();
                showToast("Topic step added.");
                refreshAll();
            } catch (RuntimeException ex) {
                showAlert(alertLbl, ex.getMessage());
            }
        });

        showModal("Add Topic Step", body, new HBox(8, cancelBtn, addBtn));
    }

    private void openGrantTokensModal(Admin admin, Mentee mentee) {
        Label targetLbl = new Label("Mentee: " + mentee.getFullName() + " (WA: " + mentee.getWhatsappNumber() + ")");

        List<MentoringClass> classes = service.getAllClasses();
        ComboBox<MentoringClass> classCombo = createClassCombo(classes, selectedClassId);

        ComboBox<YearMonth> monthCombo = new ComboBox<>();
        monthCombo.getStyleClass().add("input-field");
        monthCombo.setMaxWidth(Double.MAX_VALUE);
        YearMonth nowYm = YearMonth.now();
        for (int offset = -2; offset <= 5; offset++) {
            monthCombo.getItems().add(nowYm.plusMonths(offset));
        }
        monthCombo.setValue(nowYm);
        monthCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(YearMonth ym) {
                return ym == null ? "" : ym.format(MONTH_LONG_FMT) + " (" + ym + ")";
            }

            @Override
            public YearMonth fromString(String s) {
                return null;
            }
        });

        TextField amountField = new TextField("4");
        amountField.getStyleClass().add("input-field");

        TextField proofField = new TextField();
        proofField.setPromptText("Transfer verified via WA");
        proofField.getStyleClass().add("input-field");

        HBox row = new HBox(10,
                createLabeledField("Target month", monthCombo),
                createLabeledField("Token amount", amountField)
        );
        HBox.setHgrow(row.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);

        Label alertLbl = createHiddenAlert();

        VBox body = new VBox(10,
                targetLbl,
                createLabeledField("Class / Course", classCombo),
                row,
                createLabeledField("WhatsApp verification note", proofField),
                alertLbl
        );

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button grantBtn = new Button("Grant Tokens");
        grantBtn.getStyleClass().add("btn-lime");
        grantBtn.setOnAction(e -> {
            try {
                if (classCombo.getValue() == null) {
                    throw new IllegalArgumentException("Please select a class");
                }
                int amount = Integer.parseInt(amountField.getText().trim());
                TokenGrantRecord rec = service.grantMonthlyTokens(
                        admin.getId(),
                        mentee.getId(),
                        classCombo.getValue().getId(),
                        amount,
                        monthCombo.getValue(),
                        proofField.getText()
                );
                closeModal();
                showToast("Granted +" + rec.getAmount() + " tokens for " + rec.getClassName()
                        + " (" + rec.getTargetMonth().format(MONTH_LONG_FMT) + ").");
                refreshAll();
            } catch (NumberFormatException ex) {
                showAlert(alertLbl, "Token amount must be a number");
            } catch (RuntimeException ex) {
                showAlert(alertLbl, ex.getMessage());
            }
        });

        showModal("Grant Course & Month Tokens", body, new HBox(8, cancelBtn, grantBtn));
    }

    private void openAccountSettingsModal() {
        Account current = getCurrentUser();
        if (current == null) {
            return;
        }

        Label nameLbl = new Label(current.getFullName());
        nameLbl.getStyleClass().add("h2");

        String detail = current instanceof Mentee m
                ? "Mentee \u00B7 @" + current.getUsername() + " \u00B7 WA: " + m.getWhatsappNumber()
                : "Admin \u00B7 @" + current.getUsername() + " \u00B7 " + ((Admin) current).getDivision();
        Label metaLbl = new Label(detail);
        metaLbl.getStyleClass().add("subtitle");
        metaLbl.setWrapText(true);

        Label emailLbl = new Label("Email: " + current.getEmail());
        emailLbl.setStyle("-fx-font-size: 13px; -fx-text-fill: #1246A2;");

        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("Enter new password");
        newPassField.getStyleClass().add("input-field");

        Label alertLbl = createHiddenAlert();

        Button updatePassBtn = new Button("Update Password");
        updatePassBtn.getStyleClass().add("btn-soft");
        updatePassBtn.setOnAction(e -> {
            String candidate = newPassField.getText();
            if (candidate == null || candidate.trim().isEmpty()) {
                showAlert(alertLbl, "Password cannot be empty");
                return;
            }
            openConfirmActionModal(
                    "Confirm Password Change",
                    "Update password for @" + current.getUsername() + "?",
                    "Update Password",
                    () -> {
                        try {
                            current.setPassword(candidate);
                            showToast("Password updated.");
                        } catch (RuntimeException ex) {
                            showToast(ex.getMessage());
                        }
                    }
            );
        });

        VBox body = new VBox(12,
                new VBox(4, nameLbl, metaLbl, emailLbl),
                createLabeledField("Change password", newPassField),
                alertLbl,
                updatePassBtn
        );

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("btn-soft");
        closeBtn.setOnAction(e -> closeModal());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("btn-primary");
        signOutBtn.setOnAction(e -> openConfirmActionModal(
                "Confirm Sign Out",
                "Sign out of @" + current.getUsername() + " and return to the login screen?",
                "Sign Out",
                () -> {
                    currentUserId = null;
                    showToast("Signed out.");
                    refreshAll();
                }
        ));

        showModal("Account Settings", body, new HBox(8, closeBtn, signOutBtn));
    }

    private void openConfirmActionModal(String title, String message, String confirmLabel, Runnable onConfirm) {
        Label msgLbl = new Label(message);
        msgLbl.setWrapText(true);
        msgLbl.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #1246A2;");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button confirmBtn = new Button(confirmLabel);
        confirmBtn.getStyleClass().add("btn-primary");
        confirmBtn.setOnAction(e -> {
            closeModal();
            onConfirm.run();
        });

        showModal(title, msgLbl, new HBox(8, cancelBtn, confirmBtn));
    }

    private void openAddAccountModal(Admin admin) {
        ComboBox<Role> roleCombo = new ComboBox<>();
        roleCombo.getStyleClass().add("input-field");
        roleCombo.setMaxWidth(Double.MAX_VALUE);
        roleCombo.getItems().addAll(Role.MENTEE, Role.ADMIN);
        roleCombo.setValue(Role.MENTEE);

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Nadia Kusuma");
        nameField.getStyleClass().add("input-field");

        TextField userField = new TextField();
        userField.setPromptText("e.g. nadia");
        userField.getStyleClass().add("input-field");

        TextField emailField = new TextField();
        emailField.setPromptText("e.g. nadia@example.com");
        emailField.getStyleClass().add("input-field");

        TextField extraField = new TextField();
        extraField.setPromptText("0812...");
        extraField.getStyleClass().add("input-field");
        VBox extraWrap = createLabeledField("WhatsApp number", extraField);
        Label extraLabel = (Label) extraWrap.getChildren().get(0);

        roleCombo.setOnAction(e -> {
            if (roleCombo.getValue() == Role.ADMIN) {
                extraLabel.setText("Division");
                extraField.setPromptText("e.g. Mentoring Ops");
            } else {
                extraLabel.setText("WhatsApp number");
                extraField.setPromptText("0812...");
            }
        });

        PasswordField passField = new PasswordField();
        passField.setPromptText("Initial password");
        passField.getStyleClass().add("input-field");

        HBox row = new HBox(10,
                createLabeledField("Username", userField),
                extraWrap
        );
        HBox.setHgrow(row.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);

        Label alertLbl = createHiddenAlert();

        VBox body = new VBox(10,
                createLabeledField("Role", roleCombo),
                createLabeledField("Full name", nameField),
                row,
                createLabeledField("Email", emailField),
                createLabeledField("Password", passField),
                alertLbl
        );

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-soft");
        cancelBtn.setOnAction(e -> closeModal());

        Button createBtn = new Button("Create Account");
        createBtn.getStyleClass().add("btn-lime");
        createBtn.setOnAction(e -> {
            try {
                if (roleCombo.getValue() == Role.ADMIN) {
                    Admin created = service.createAdminAccount(
                            admin.getId(),
                            userField.getText(),
                            nameField.getText(),
                            emailField.getText(),
                            extraField.getText(),
                            passField.getText()
                    );
                    showToast("Admin account \"" + created.getUsername() + "\" created.");
                } else {
                    Mentee created = service.createMenteeAccount(
                            admin.getId(),
                            userField.getText(),
                            nameField.getText(),
                            emailField.getText(),
                            extraField.getText(),
                            passField.getText()
                    );
                    showToast("Mentee account \"" + created.getUsername() + "\" created.");
                }
                closeModal();
                refreshAll();
            } catch (RuntimeException ex) {
                showAlert(alertLbl, ex.getMessage());
            }
        });

        showModal("Add New Account", body, new HBox(8, cancelBtn, createBtn));
    }

    private ComboBox<MentoringClass> createClassCombo(List<MentoringClass> classes, String defaultId) {
        ComboBox<MentoringClass> combo = new ComboBox<>();
        combo.getStyleClass().add("input-field");
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.getItems().addAll(classes);
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(MentoringClass cls) {
                return cls == null ? "" : cls.getName();
            }

            @Override
            public MentoringClass fromString(String s) {
                return null;
            }
        });
        classes.stream()
                .filter(c -> c.getId().equals(defaultId))
                .findFirst()
                .or(() -> classes.stream().findFirst())
                .ifPresent(combo::setValue);
        return combo;
    }

    private VBox createLabeledField(String labelText, Node input) {
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #1246A2;");
        return new VBox(4, lbl, input);
    }

    private Label createHiddenAlert() {
        Label lbl = new Label();
        lbl.getStyleClass().add("inline-alert");
        lbl.setWrapText(true);
        lbl.setVisible(false);
        lbl.setManaged(false);
        return lbl;
    }

    private void showAlert(Label alertLbl, String msg) {
        alertLbl.setText(msg);
        alertLbl.setVisible(true);
        alertLbl.setManaged(true);
    }

    private void showToast(String message) {
        toastLabel.setText(message);
        toastLabel.setVisible(true);
        toastLabel.setManaged(true);
        if (toastTimer != null) {
            toastTimer.stop();
        }
        toastTimer = new PauseTransition(Duration.seconds(3.5));
        toastTimer.setOnFinished(e -> {
            toastLabel.setVisible(false);
            toastLabel.setManaged(false);
        });
        toastTimer.play();
    }

    private String findAccountName(String accountId) {
        return service.getAllAccounts().stream()
                .filter(a -> a.getId().equals(accountId))
                .map(Account::getFullName)
                .findFirst()
                .orElse(accountId);
    }

    private String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            if (!parts[i].isEmpty()) {
                sb.append(Character.toUpperCase(parts[i].charAt(0)));
            }
        }
        return sb.toString();
    }
}
