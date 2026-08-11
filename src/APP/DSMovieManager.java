package APP;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.Stack;

public class DSMovieManager extends Application {

    /* =========================================================================
       1. DATA MODELS & DATA STRUCTURES
       ========================================================================= */

    static class Movie {
        String id;
        String title;
        String genre;
        double price;
        double rating;
        String imageUrl;
        int rows = 4;
        int cols = 6;
        boolean[][] occupiedSeats;
        double totalRevenue = 0.0;

        Movie(String id, String title, String genre, double price, double rating, String imageUrl) {
            this.id = id;
            this.title = title;
            this.genre = genre;
            this.price = price;
            this.rating = rating;
            this.imageUrl = imageUrl;
            this.occupiedSeats = new boolean[rows][cols];
        }

        int getAvailableSeatsCount() {
            int count = 0;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (!occupiedSeats[r][c]) count++;
                }
            }
            return count;
        }

        int getTotalSeats() {
            return rows * cols;
        }
    }

    // LINKED LIST
    static class Node {
        Movie movie;
        Node next;
        Node(Movie m) { this.movie = m; }
    }

    static class CustomLinkedList {
        Node head;
        int size = 0;

        void add(Movie m) {
            Node newNode = new Node(m);
            size++;
            if (head == null) { head = newNode; return; }
            Node cur = head;
            while (cur.next != null) cur = cur.next;
            cur.next = newNode;
        }

        boolean remove(String movieId) {
            if (head == null) return false;
            if (head.movie.id.equals(movieId)) {
                head = head.next;
                size--;
                return true;
            }
            Node cur = head;
            while (cur.next != null && !cur.next.movie.id.equals(movieId)) {
                cur = cur.next;
            }
            if (cur.next != null) {
                cur.next = cur.next.next;
                size--;
                return true;
            }
            return false;
        }

        void sortByRatingDescending() {
            ArrayList<Movie> list = toArrayList();
            list.sort((a, b) -> Double.compare(b.rating, a.rating));
            rebuildFromList(list);
        }

        void sortByPriceAscending() {
            ArrayList<Movie> list = toArrayList();
            list.sort((a, b) -> Double.compare(a.price, b.price));
            rebuildFromList(list);
        }

        void sortByPriceDescending() {
            ArrayList<Movie> list = toArrayList();
            list.sort((a, b) -> Double.compare(b.price, a.price));
            rebuildFromList(list);
        }

        ArrayList<Movie> toArrayList() {
            ArrayList<Movie> list = new ArrayList<>();
            Node cur = head;
            while (cur != null) {
                list.add(cur.movie);
                cur = cur.next;
            }
            return list;
        }

        private void rebuildFromList(ArrayList<Movie> list) {
            head = null;
            size = 0;
            for (Movie m : list) {
                add(m);
            }
        }
    }

    // QUEUE FOR BOOKINGS
    static class TicketBooking {
        String bookingId;
        String customerName;
        String movieTitle;
        Set<String> seats;
        double totalPaid;
        String paymentMethod;
        String timestamp;

        TicketBooking(String id, String name, String title, Set<String> seats, double paid, String method) {
            this.bookingId = id;
            this.customerName = name;
            this.movieTitle = title;
            this.seats = seats;
            this.totalPaid = paid;
            this.paymentMethod = method;
            this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        }
    }

    static class CustomQueue {
        private final ArrayList<TicketBooking> queue = new ArrayList<>();
        
        void enqueue(TicketBooking b) { queue.add(b); }
        TicketBooking dequeue() { return queue.isEmpty() ? null : queue.remove(0); }
        ArrayList<TicketBooking> getAll() { return new ArrayList<>(queue); }
        
        boolean removeBooking(String bookingId) {
            return queue.removeIf(b -> b.bookingId.equalsIgnoreCase(bookingId));
        }
    }

    /* =========================================================================
       2. GLOBAL APP STATE & DASHBOARD
       ========================================================================= */

    private final CustomLinkedList activeMovies = new CustomLinkedList();
    private final CustomQueue bookingLogQueue = new CustomQueue();
    private final Stack<TicketBooking> undoStack = new Stack<>();

    private static final String CRIMSON = "#9E1B32";
    private static final String BG_DARK = "#08080a";
    private static final String PANEL_DARK = "#121215";
    private static final String BORDER_DARK = "#222225";
    private static final String MUTED = "#8a8a90";

    private FlowPane movieGrid = new FlowPane(22, 22);
    private Label totalRevenueLabel = new Label("$0.00");
    private Label activeMoviesLabel = new Label("0");
    private Label totalBookingsLabel = new Label("0");
    private TextField searchField = new TextField();
    private ComboBox<String> sortComboBox = new ComboBox<>();
    private Label emptyStateLabel;
    private FlowPane genreFilterBar = new FlowPane(8, 8);
    private String activeGenre = null;

    private int bookingIdCounter = 1001;

    @Override
    public void start(Stage stage) {
        seedInitialData();
        stage.setTitle("CINEMA MATRIX CONTROL CONSOLE");
        stage.setScene(loginScene(stage));
        stage.show();
    }

    private void seedInitialData() {
        Movie m1 = new Movie("M-101", "The Dark Knight", "Action", 14.50, 9.0,
                "https://static0.colliderimages.com/wordpress/wp-content/uploads/2022/05/0_c9S8ajFBpwX89ZuU0.jpg");

        Movie m2 = new Movie("M-102", "Interstellar", "Sci-Fi", 16.00, 8.7,
                "https://eagleexaminer.com/wp-content/uploads/2014/11/Interstellar-640x416.jpg");

        Movie m3 = new Movie("M-103", "Harry Potter", "Fantasy", 13.50, 8.8,
                "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTtaDgyabNy1BsQVsIJAaSK8iLBtABdrEuPGkXz-8xdmUNgl-pwgp0bQGY&s=10");

        Movie m7 = new Movie("M-107", "Oppenheimer", "Drama", 15.50, 8.9,
                "https://media.themoviedb.org/t/p/w780/neeNHeXjMF5fXoCJRsOmkNGC7q.jpg");

        m1.occupiedSeats[0][1] = true; 
        m1.occupiedSeats[0][2] = true;
        m1.totalRevenue += (2 * m1.price);

        m2.occupiedSeats[1][1] = true;
        m2.totalRevenue += (1 * m2.price);

        activeMovies.add(m1); 
        activeMovies.add(m2); 
        activeMovies.add(m3);
        activeMovies.add(m7);
    }

    private Scene loginScene(Stage stage) {
        StackPane imagePane = new StackPane();
        imagePane.setPrefSize(420, 520);
        imagePane.setStyle("-fx-background-color: #121212;");

        try {
            ImageView loginBanner = new ImageView(new Image(
                    "https://images.unsplash.com/photo-1440404653325-ab127d49abc1?w=800&h=1040&fit=crop&q=80",
                    420, 520, false, true));
            loginBanner.setFitWidth(420);
            loginBanner.setFitHeight(520);
            imagePane.getChildren().add(loginBanner);
        } catch (Exception ignored) {}

        Rectangle overlay = new Rectangle(420, 520);
        overlay.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.TRANSPARENT), new Stop(1, Color.web("#0e0e10"))));
        imagePane.getChildren().add(overlay);

        VBox formCard = new VBox(16);
        formCard.setAlignment(Pos.CENTER);
        formCard.setPadding(new Insets(40));
        formCard.setPrefSize(380, 520);
        formCard.setStyle("-fx-background-color: #0e0e10;");

        Label logo = new Label("🎬 CINEMA MATRIX");
        logo.setFont(Font.font("Impact", 32));
        logo.setTextFill(Color.web(CRIMSON));

        Label subtitle = new Label("Control Console Login");
        subtitle.setTextFill(Color.web("#757575"));
        subtitle.setFont(Font.font("Segoe UI", 13));

        TextField user = new TextField();
        user.setPromptText("Username (admin)");
        styleTextField(user);
        user.setPrefWidth(300);

        PasswordField pass = new PasswordField();
        pass.setPromptText("Password (1234)");
        styleTextField(pass);
        pass.setPrefWidth(300);

        Label errorMsg = new Label();
        errorMsg.setTextFill(Color.web(CRIMSON));
        errorMsg.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        Button loginBtn = createDarkCrimsonThemeBtn("ENTER WORKSPACE");
        loginBtn.setPrefWidth(300);
        loginBtn.setPrefHeight(42);
        loginBtn.setDefaultButton(true);

        Runnable attemptLogin = () -> {
            if (user.getText().equals("admin") && pass.getText().equals("1234")) {
                stage.setScene(fadeIn(mainDashboardScene(stage)));
            } else {
                errorMsg.setText("❌ Invalid Credentials — try admin / 1234");
            }
        };

        loginBtn.setOnAction(e -> attemptLogin.run());
        pass.setOnAction(e -> attemptLogin.run());

        formCard.getChildren().addAll(logo, subtitle, user, pass, loginBtn, errorMsg);

        HBox splitContainer = new HBox(imagePane, formCard);
        splitContainer.setMaxSize(800, 520);
        splitContainer.setStyle("-fx-background-color: #0e0e10; -fx-background-radius: 16; " +
                                "-fx-border-color: " + CRIMSON + "; -fx-border-radius: 16; -fx-border-width: 1.5;");

        Rectangle clip = new Rectangle(800, 520);
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        splitContainer.setClip(clip);

        StackPane root = new StackPane(splitContainer);
        root.setStyle("-fx-background-color: #050505;");
        return new Scene(root, 1220, 800);
    }

    private Scene mainDashboardScene(Stage stage) {
        Label brand = new Label("🎬 CINEMA MATRIX");
        brand.setFont(Font.font("Impact", 26));
        brand.setTextFill(Color.web(CRIMSON));

        Label brandSub = new Label("CONTROL CONSOLE");
        brandSub.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        brandSub.setTextFill(Color.web(MUTED));

        VBox brandBox = new VBox(2, brand, brandSub);
        brandBox.setPadding(new Insets(0, 0, 8, 0));

        Button addBtn = createDarkCrimsonThemeBtn("➕  Add Movie");
        Button historyBtn = createOutlineDarkCrimsonBtn("📜  Booking History");
        Button undoBtn = createOutlineDarkCrimsonBtn("⏪  Undo Last Booking");
        Button heapBtn = createOutlineDarkCrimsonBtn("🏆  Trending Movies");
        Button logoutBtn = createOutlineDarkCrimsonBtn("🔒  Exit");

        Button[] sideButtons = {addBtn, historyBtn, undoBtn, heapBtn, logoutBtn};
        for (Button btn : sideButtons) {
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setAlignment(Pos.CENTER_LEFT);
            btn.setPrefHeight(38);
        }

        addBtn.setOnAction(e -> openAddMovieModal());
        historyBtn.setOnAction(e -> openBookingHistoryModal());
        undoBtn.setOnAction(e -> undoLastBooking());
        heapBtn.setOnAction(e -> showTrendingMoviesModal());
        logoutBtn.setOnAction(e -> stage.setScene(fadeIn(loginScene(stage))));

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: " + BORDER_DARK + ";");

        VBox sidebarStack = new VBox(8, brandBox, sep, addBtn, historyBtn, undoBtn, heapBtn);
        VBox.setVgrow(sidebarStack, Priority.ALWAYS);

        VBox sidebarBottom = new VBox(logoutBtn);

        BorderPane sidebar = new BorderPane();
        sidebar.setTop(sidebarStack);
        sidebar.setBottom(sidebarBottom);
        sidebar.setPadding(new Insets(24, 18, 24, 18));
        sidebar.setPrefWidth(240);
        sidebar.setStyle("-fx-background-color: " + PANEL_DARK + "; -fx-border-color: " + BORDER_DARK + "; -fx-border-width: 0 1 0 0;");

        HBox metricsBar = new HBox(22,
            createMetricCard("TOTAL REVENUE", totalRevenueLabel),
            createMetricCard("ACTIVE MOVIES", activeMoviesLabel),
            createMetricCard("TOTAL BOOKINGS", totalBookingsLabel)
        );
        metricsBar.setPadding(new Insets(20, 24, 10, 24));

        searchField.setPromptText("🔍  Search movie title...");
        searchField.setPrefWidth(300);
        styleTextField(searchField);
        searchField.textProperty().addListener((obs, oldV, newV) -> applyFiltersAndRefresh());

        sortComboBox.getItems().addAll(
            "Sort: Default",
            "Sort by Rating (High → Low)",
            "Sort by Price (Low → High)",
            "Sort by Price (High → Low)"
        );
        sortComboBox.setValue("Sort: Default");
        
        styleDarkComboBox(sortComboBox);
        sortComboBox.setOnAction(e -> handleSortingSelection());

        HBox topFilterBarBox = new HBox(15, searchField, sortComboBox);
        topFilterBarBox.setAlignment(Pos.CENTER_LEFT);
        topFilterBarBox.setPadding(new Insets(8, 24, 4, 24));

        genreFilterBar.setPadding(new Insets(0, 24, 12, 24));
        rebuildGenreFilterBar();

        movieGrid.setPadding(new Insets(12, 24, 24, 24));

        emptyStateLabel = new Label("🎬  No movies match your selected filters.");
        emptyStateLabel.setTextFill(Color.web(MUTED));
        emptyStateLabel.setFont(Font.font("Segoe UI", 14));
        emptyStateLabel.setVisible(false);
        emptyStateLabel.setManaged(false);

        VBox gridWrapper = new VBox(12, emptyStateLabel, movieGrid);
        gridWrapper.setAlignment(Pos.TOP_CENTER);

        ScrollPane scrollPane = new ScrollPane(gridWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        VBox centerLayout = new VBox(metricsBar, topFilterBarBox, genreFilterBar, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        centerLayout.setStyle("-fx-background-color: " + BG_DARK + ";");

        BorderPane mainLayout = new BorderPane();
        mainLayout.setLeft(sidebar);
        mainLayout.setCenter(centerLayout);

        refreshDashboard();

        return new Scene(mainLayout, 1220, 800);
    }

    private void styleDarkComboBox(ComboBox<String> combo) {
        combo.setStyle(
            "-fx-background-color: " + PANEL_DARK + "; " +
            "-fx-text-fill: white; " +
            "-fx-border-color: " + BORDER_DARK + "; " +
            "-fx-border-radius: 6; " +
            "-fx-background-radius: 6; " +
            "-fx-padding: 2 6;"
        );

        combo.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: " + PANEL_DARK + ";");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: " + PANEL_DARK + "; -fx-text-fill: white; -fx-padding: 8 12;");
                }
            }
        });

        combo.setButtonCell(new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
                }
            }
        });
    }

    private void handleSortingSelection() {
        String selectedOption = sortComboBox.getValue();
        if (selectedOption == null) return;

        if (selectedOption.contains("Rating")) {
            activeMovies.sortByRatingDescending();
        } else if (selectedOption.contains("Price (Low → High)")) {
            activeMovies.sortByPriceAscending();
        } else if (selectedOption.contains("Price (High → Low)")) {
            activeMovies.sortByPriceDescending();
        }
        applyFiltersAndRefresh();
    }

    private Scene fadeIn(Scene scene) {
        if (scene.getRoot() != null) {
            FadeTransition ft = new FadeTransition(Duration.millis(220), scene.getRoot());
            ft.setFromValue(0);
            ft.setToValue(1);
            ft.play();
        }
        return scene;
    }

    /* =========================================================================
       3. ACTION METHODS
       ========================================================================= */

    private void undoLastBooking() {
        if (undoStack.isEmpty()) {
            showCustomAlert("NO RECENT BOOKINGS", "There are no recent bookings to undo!");
            return;
        }

        TicketBooking lastBooking = undoStack.pop();
        Movie targetMovie = findMovieByTitle(lastBooking.movieTitle);

        if (targetMovie != null) {
            targetMovie.totalRevenue = Math.max(0, targetMovie.totalRevenue - lastBooking.totalPaid);
            
            for (String seat : lastBooking.seats) {
                int r = seat.charAt(0) - 'A';
                int c = Integer.parseInt(seat.substring(1)) - 1;
                targetMovie.occupiedSeats[r][c] = false;
            }
        }

        bookingLogQueue.removeBooking(lastBooking.bookingId);
        refreshDashboard();

        showCustomAlert("UNDO SUCCESSFUL ⏪", 
                "Cancelled Booking ID: " + lastBooking.bookingId + "\n" +
                "Customer: " + lastBooking.customerName + "\n" +
                "Refunded: $" + String.format("%.2f", lastBooking.totalPaid));
    }

    private Movie findMovieByTitle(String title) {
        Node cur = activeMovies.head;
        while (cur != null) {
            if (cur.movie.title.equalsIgnoreCase(title)) return cur.movie;
            cur = cur.next;
        }
        return null;
    }

    private void showTrendingMoviesModal() {
        PriorityQueue<Movie> maxHeap = new PriorityQueue<>(
            (a, b) -> Double.compare(b.totalRevenue, a.totalRevenue)
        );

        Node cur = activeMovies.head;
        while (cur != null) {
            maxHeap.add(cur.movie);
            cur = cur.next;
        }

        StringBuilder sb = new StringBuilder("🏆 TOP TRENDING MOVIES:\n\n");
        int rank = 1;
        while (!maxHeap.isEmpty() && rank <= 3) {
            Movie m = maxHeap.poll();
            sb.append(String.format("%d. %s\n   • Revenue: $%.2f\n   • Rating: ⭐%.1f\n\n", 
                    rank++, m.title, m.totalRevenue, m.rating));
        }

        showCustomAlert("TRENDING MOVIES", sb.toString());
    }

    /* =========================================================================
       4. VISUAL MOVIE CARDS & FILTERS
       ========================================================================= */

    private void refreshDashboard() {
        rebuildGenreFilterBar();
        applyFiltersAndRefresh();
        updateMetrics();
    }

    private void rebuildGenreFilterBar() {
        genreFilterBar.getChildren().clear();

        java.util.LinkedHashSet<String> genres = new java.util.LinkedHashSet<>();
        genres.add("Action");
        genres.add("Drama");
        genres.add("Fantasy");
        genres.add("Sci-Fi");
        genres.add("Horror");
        genres.add("Comedy");
        genres.add("Animation");
        genres.add("Romance");
        genres.add("Thriller");
        genres.add("Adventure");

        Node cur = activeMovies.head;
        while (cur != null) {
            if (cur.movie.genre != null && !cur.movie.genre.isEmpty()) {
                genres.add(cur.movie.genre);
            }
            cur = cur.next;
        }

        genreFilterBar.getChildren().add(makeGenreChip("All", activeGenre == null));
        for (String g : genres) {
            genreFilterBar.getChildren().add(makeGenreChip(g, g.equalsIgnoreCase(activeGenre)));
        }
    }

    private Button makeGenreChip(String label, boolean selected) {
        Button chip = new Button(label);
        chip.setPrefHeight(30);
        String selectedStyle = "-fx-background-color: " + CRIMSON + "; -fx-text-fill: white; -fx-font-weight: bold; " +
                "-fx-background-radius: 16; -fx-padding: 4 14; -fx-cursor: hand; -fx-font-size: 11px;";
        String unselectedStyle = "-fx-background-color: " + PANEL_DARK + "; -fx-text-fill: " + MUTED + "; -fx-font-weight: bold; " +
                "-fx-border-color: " + BORDER_DARK + "; -fx-border-radius: 16; -fx-background-radius: 16; -fx-padding: 4 14; -fx-cursor: hand; -fx-font-size: 11px;";

        chip.setStyle(selected ? selectedStyle : unselectedStyle);
        chip.setOnAction(e -> {
            activeGenre = "All".equalsIgnoreCase(label) ? null : label;
            rebuildGenreFilterBar();
            applyFiltersAndRefresh();
        });
        return chip;
    }

    private void applyFiltersAndRefresh() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        ArrayList<Movie> filtered = new ArrayList<>();
        Node cur = activeMovies.head;
        while (cur != null) {
            Movie m = cur.movie;
            boolean matchesGenre = (activeGenre == null) || m.genre.equalsIgnoreCase(activeGenre);
            boolean matchesSearch = query.isEmpty() || m.title.toLowerCase().contains(query);
            if (matchesGenre && matchesSearch) filtered.add(m);
            cur = cur.next;
        }

        refreshMovieGrid(filtered);
    }

    private void updateMetrics() {
        double total = 0.0;
        int count = 0;
        Node cur = activeMovies.head;

        while (cur != null) {
            total += cur.movie.totalRevenue;
            count++;
            cur = cur.next;
        }

        totalRevenueLabel.setText(String.format("$%.2f", total));
        activeMoviesLabel.setText(String.valueOf(count));
        totalBookingsLabel.setText(String.valueOf(bookingLogQueue.getAll().size()));
    }

    private void refreshMovieGrid(ArrayList<Movie> toShow) {
        movieGrid.getChildren().clear();

        boolean empty = toShow.isEmpty();
        emptyStateLabel.setVisible(empty);
        emptyStateLabel.setManaged(empty);
        movieGrid.setVisible(!empty);
        movieGrid.setManaged(!empty);

        for (Movie m : toShow) {
            movieGrid.getChildren().add(createMovieCard(m));
        }
    }

    private VBox createMovieCard(Movie m) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(14));
        card.setPrefWidth(300);
        String baseCardStyle = "-fx-background-color: " + PANEL_DARK + "; -fx-background-radius: 12; " +
                      "-fx-border-color: " + BORDER_DARK + "; -fx-border-radius: 12; -fx-border-width: 1;";
        String hoverCardStyle = "-fx-background-color: " + PANEL_DARK + "; -fx-background-radius: 12; " +
                      "-fx-border-color: " + CRIMSON + "; -fx-border-radius: 12; -fx-border-width: 1.5;";
        card.setStyle(baseCardStyle);

        StackPane posterBox = new StackPane();
        posterBox.setPrefSize(272, 170);
        posterBox.setStyle("-fx-background-color: #000000; -fx-background-radius: 8;");

        try {
            Image img = new Image(m.imageUrl, 272, 170, false, true, true);
            ImageView posterView = new ImageView(img);
            posterView.setFitWidth(272);
            posterView.setFitHeight(170);

            Rectangle clip = new Rectangle(272, 170);
            clip.setArcWidth(10);
            clip.setArcHeight(10);
            posterView.setClip(clip);

            posterBox.getChildren().add(posterView);
        } catch (Exception ignored) {
            Label fallback = new Label("🎞");
            fallback.setFont(Font.font(36));
            fallback.setTextFill(Color.web(MUTED));
            posterBox.getChildren().add(fallback);
        }

        Rectangle posterShade = new Rectangle(272, 170);
        posterShade.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.65, Color.TRANSPARENT), new Stop(1, Color.rgb(0, 0, 0, 0.55))));
        Rectangle shadeClip = new Rectangle(272, 170);
        shadeClip.setArcWidth(10);
        shadeClip.setArcHeight(10);
        posterShade.setClip(shadeClip);
        posterBox.getChildren().add(posterShade);

        Label genreChip = new Label(m.genre.toUpperCase());
        genreChip.setStyle("-fx-background-color: rgba(0,0,0,0.55); -fx-text-fill: white; " +
                "-fx-padding: 3 8; -fx-background-radius: 6; -fx-font-size: 10px; -fx-font-weight: bold;");
        StackPane.setAlignment(genreChip, Pos.BOTTOM_LEFT);
        StackPane.setMargin(genreChip, new Insets(0, 0, 8, 8));
        posterBox.getChildren().add(genreChip);

        Label ratingBadge = new Label(String.format("⭐ %.1f", m.rating));
        ratingBadge.setStyle("-fx-background-color: rgba(158, 27, 50, 0.85); -fx-text-fill: white; " +
                             "-fx-padding: 3 8; -fx-background-radius: 6; -fx-font-weight: bold; -fx-font-size: 11px;");
        StackPane.setAlignment(ratingBadge, Pos.TOP_RIGHT);
        StackPane.setMargin(ratingBadge, new Insets(8, 8, 0, 0));
        posterBox.getChildren().add(ratingBadge);

        Label title = new Label(m.title);
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        title.setTextFill(Color.WHITE);
        title.setWrapText(true);

        Label detailsLabel = new Label(String.format("$%.2f / seat", m.price));
        detailsLabel.setTextFill(Color.web(MUTED));

        int available = m.getAvailableSeatsCount();
        int totalSeats = m.getTotalSeats();
        Label seatsLbl = new Label(available > 0
                ? String.format("● %d / %d seats available", available, totalSeats)
                : "● SOLD OUT");
        seatsLbl.setTextFill(available > 0 ? Color.web("#3ecf6f") : Color.web(CRIMSON));
        seatsLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        ProgressBar occupancyBar = new ProgressBar((totalSeats - available) / (double) totalSeats);
        occupancyBar.setMaxWidth(Double.MAX_VALUE);
        occupancyBar.setStyle("-fx-accent: " + CRIMSON + ";");

        Button bookBtn = createDarkCrimsonThemeBtn(available > 0 ? "🎟 Book Ticket" : "SOLD OUT");
        bookBtn.setMaxWidth(Double.MAX_VALUE);
        bookBtn.setDisable(available == 0);
        bookBtn.setOnAction(e -> openSeatingModal(m));

        Button delBtn = createOutlineDarkCrimsonBtn("🗑");
        delBtn.setOnAction(e -> {
            activeMovies.remove(m.id);
            refreshDashboard();
        });

        HBox cardFooter = new HBox(8, bookBtn, delBtn);
        HBox.setHgrow(bookBtn, Priority.ALWAYS);

        card.getChildren().addAll(posterBox, title, detailsLabel, seatsLbl, occupancyBar, cardFooter);

        card.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(140), card);
            st.setToX(1.025); st.setToY(1.025); st.play();
            card.setStyle(hoverCardStyle);
        });

        card.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(140), card);
            st.setToX(1.0); st.setToY(1.0); st.play();
            card.setStyle(baseCardStyle);
        });

        return card;
    }

    private void openAddMovieModal() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Catalog Movie");
        dialog.setHeaderText(null);

        DialogPane dp = dialog.getDialogPane();
        applyDarkDialogChrome(dp);

        TextField idTxt = new TextField("M-" + (System.currentTimeMillis() % 1000)); styleTextField(idTxt);
        TextField titleTxt = new TextField(); titleTxt.setPromptText("e.g. Inception"); styleTextField(titleTxt);
        
        ComboBox<String> genreBox = new ComboBox<>();
        genreBox.setEditable(true);
        genreBox.getItems().addAll("Action", "Sci-Fi", "Fantasy", "Drama", "Horror", "Comedy", "Animation", "Romance", "Thriller", "Adventure");
        genreBox.setPromptText("Select or Type Genre");
        genreBox.setMaxWidth(Double.MAX_VALUE);
        styleDarkComboBox(genreBox);

        TextField priceTxt = new TextField(); priceTxt.setPromptText("e.g. 15.50"); styleTextField(priceTxt);
        TextField ratingTxt = new TextField(); ratingTxt.setPromptText("1.0 - 10.0 (e.g. 8.8)"); styleTextField(ratingTxt);

        TextField imgUrlTxt = new TextField(); imgUrlTxt.setPromptText("Paste Image URL or Browse File...");
        imgUrlTxt.setPrefWidth(220);
        styleTextField(imgUrlTxt);

        Button browseBtn = createDarkCrimsonThemeBtn("📁 Browse");
        browseBtn.setPrefHeight(35);
        browseBtn.setOnAction(e -> {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Select Movie Poster Image");
            fc.getExtensionFilters().addAll(
                new javafx.stage.FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp")
            );
            java.io.File selectedFile = fc.showOpenDialog(dp.getScene().getWindow());
            if (selectedFile != null) {
                imgUrlTxt.setText(selectedFile.toURI().toString());
            }
        });

        HBox imageInputBox = new HBox(8, imgUrlTxt, browseBtn);
        HBox.setHgrow(imgUrlTxt, Priority.ALWAYS);

        VBox dialogLayout = new VBox(10,
            formLabel("Movie Entry ID:"), idTxt,
            formLabel("Title:"), titleTxt,
            formLabel("Genre:"), genreBox,
            formLabel("Ticket Price ($):"), priceTxt,
            formLabel("Rating (1-10):"), ratingTxt,
            formLabel("Poster Image (File or URL):"), imageInputBox
        );
        dialogLayout.setPadding(new Insets(10));
        dialogLayout.setPrefWidth(320);

        dp.setContent(dialogLayout);
        ButtonType addType = new ButtonType("Add to Catalog", ButtonBar.ButtonData.OK_DONE);
        dp.getButtonTypes().addAll(addType, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == addType) {
                String imgUrl = imgUrlTxt.getText().trim();
                String genre = genreBox.getValue() != null ? genreBox.getValue().trim() : "";

                if (imgUrl.isEmpty()) {
                    showCustomAlert("IMAGE REQUIRED", "Please enter an image URL or choose a local image file.");
                    return;
                }

                try {
                    double price = Double.parseDouble(priceTxt.getText().trim());
                    double rating = Double.parseDouble(ratingTxt.getText().trim());
                    String title = titleTxt.getText().trim();

                    if (title.isEmpty() || genre.isEmpty()) {
                        showCustomAlert("INPUT ERROR", "Title and Genre cannot be empty.");
                        return;
                    }
                    if (rating < 0 || rating > 10) {
                        showCustomAlert("INPUT ERROR", "Rating must be between 0 and 10.");
                        return;
                    }
                    if (price < 0) {
                        showCustomAlert("INPUT ERROR", "Price cannot be negative.");
                        return;
                    }

                    Movie m = new Movie(idTxt.getText().trim(), title, genre, price, rating, imgUrl);
                    activeMovies.add(m);
                    refreshDashboard();
                } catch (Exception ex) {
                    showCustomAlert("INPUT ERROR", "Please provide valid numeric price and rating values.");
                }
            }
        });
    }

    private void openSeatingModal(Movie movie) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Seat Selection - " + movie.title);
        dialog.setHeaderText(null);

        DialogPane dp = dialog.getDialogPane();
        applyDarkDialogChrome(dp);

        GridPane seatsGrid = new GridPane();
        seatsGrid.setHgap(8); 
        seatsGrid.setVgap(8);
        seatsGrid.setAlignment(Pos.CENTER);

        Set<String> selectedSeats = new HashSet<>();

        Label liveTotalLabel = new Label("Total: $0.00 (0 Seats Selected)");
        liveTotalLabel.setStyle("-fx-text-fill: #3ecf6f; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 6 12; " +
                                "-fx-background-color: #121215; -fx-background-radius: 6; -fx-border-color: #222225; -fx-border-radius: 6;");

        for (int r = 0; r < movie.rows; r++) {
            for (int c = 0; c < movie.cols; c++) {
                String seatId = (char) ('A' + r) + String.valueOf(c + 1);
                Button seatBtn = new Button(seatId);
                seatBtn.setPrefSize(42, 42);

                boolean isOccupied = movie.occupiedSeats[r][c];
                if (isOccupied) {
                    seatBtn.setStyle("-fx-background-color: #333338; -fx-text-fill: #55555e; -fx-font-weight: bold;");
                    seatBtn.setDisable(true);
                } else {
                    String idleStyle = "-fx-background-color: #1e1e24; -fx-text-fill: white; -fx-border-color: #333338; -fx-cursor: hand; -fx-border-radius: 4; -fx-background-radius: 4;";
                    String selectedStyle = "-fx-background-color: " + CRIMSON + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-cursor: hand; -fx-border-radius: 4; -fx-background-radius: 4;";

                    seatBtn.setStyle(idleStyle);

                    seatBtn.setOnMouseEntered(ev -> {
                        if (!selectedSeats.contains(seatId)) {
                            seatBtn.setStyle("-fx-background-color: #2a2a32; -fx-text-fill: white; -fx-border-color: " + CRIMSON + "; -fx-cursor: hand; -fx-border-radius: 4; -fx-background-radius: 4;");
                        }
                    });

                    seatBtn.setOnMouseExited(ev -> {
                        if (!selectedSeats.contains(seatId)) {
                            seatBtn.setStyle(idleStyle);
                        }
                    });

                    seatBtn.setOnAction(e -> {
                        if (selectedSeats.contains(seatId)) {
                            selectedSeats.remove(seatId);
                            seatBtn.setStyle(idleStyle);
                        } else {
                            selectedSeats.add(seatId);
                            seatBtn.setStyle(selectedStyle);
                        }
                        
                        double currentTotal = selectedSeats.size() * movie.price;
                        liveTotalLabel.setText(String.format("Total: $%.2f (%d Seat%s Selected)", 
                                currentTotal, selectedSeats.size(), selectedSeats.size() == 1 ? "" : "s"));
                    });
                }
                seatsGrid.add(seatBtn, c, r);
            }
        }

        TextField nameField = new TextField();
        nameField.setPromptText("Enter Customer Name");
        styleTextField(nameField);

        Label screenLabel = new Label("─── SCREEN THIS WAY ───");
        screenLabel.setTextFill(Color.web(MUTED));
        screenLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));

        VBox customerNameBox = new VBox(6, formLabel("Customer Name:"), nameField);

        VBox modalLayout = new VBox(14, screenLabel, seatsGrid, liveTotalLabel, customerNameBox);
        modalLayout.setAlignment(Pos.CENTER);
        modalLayout.setPadding(new Insets(16));

        dp.setContent(modalLayout);
        ButtonType nextPaymentType = new ButtonType("Proceed to Payment 💳", ButtonBar.ButtonData.OK_DONE);
        dp.getButtonTypes().addAll(nextPaymentType, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == nextPaymentType) {
                if (selectedSeats.isEmpty()) {
                    showCustomAlert("NO SEATS SELECTED", "Please select at least one seat to proceed.");
                    return;
                }
                String custName = nameField.getText().trim();
                if (custName.isEmpty()) custName = "Guest Customer";

                double totalPaid = selectedSeats.size() * movie.price;
                
                openPaymentModal(movie, selectedSeats, custName, totalPaid);
            }
        });
    }

    private void openPaymentModal(Movie movie, Set<String> selectedSeats, String customerName, double totalPaid) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Payment Checkout - " + movie.title);
        dialog.setHeaderText(null);

        DialogPane dp = dialog.getDialogPane();
        applyDarkDialogChrome(dp);

        Label summaryLabel = new Label(String.format("Customer: %s\nSeats: %s\nTotal Payable: $%.2f", 
                customerName, selectedSeats.toString(), totalPaid));
        summaryLabel.setTextFill(Color.WHITE);
        summaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));

        ComboBox<String> paymentMethodBox = new ComboBox<>();
        paymentMethodBox.getItems().addAll("Credit/Debit Card", "Cash at Counter");
        paymentMethodBox.setValue("Credit/Debit Card");
        paymentMethodBox.setMaxWidth(Double.MAX_VALUE);
        styleDarkComboBox(paymentMethodBox);

        TextField cardNumberField = new TextField();
        cardNumberField.setPromptText("Enter Card Number / Reference");
        styleTextField(cardNumberField);

        VBox cardDetailsBox = new VBox(6, formLabel("Account / Card Details:"), cardNumberField);

        paymentMethodBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCard = "Credit/Debit Card".equals(newVal);
            cardDetailsBox.setVisible(isCard);
            cardDetailsBox.setManaged(isCard);
        });

        VBox paymentLayout = new VBox(12, 
            summaryLabel, 
            formLabel("Select Payment Method:"), 
            paymentMethodBox,
            cardDetailsBox
        );
        paymentLayout.setPadding(new Insets(16));
        paymentLayout.setPrefWidth(350);

        dp.setContent(paymentLayout);
        ButtonType payNowBtn = new ButtonType("Pay $" + String.format("%.2f", totalPaid), ButtonBar.ButtonData.OK_DONE);
        dp.getButtonTypes().addAll(payNowBtn, ButtonType.CANCEL);

        // Attach custom button validation logic to prevent submission without valid input
        Button payButtonNode = (Button) dp.lookupButton(payNowBtn);
        payButtonNode.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String method = paymentMethodBox.getValue();
            if ("Credit/Debit Card".equals(method) && cardNumberField.getText().trim().isEmpty()) {
                showCustomAlert("CARD DETAILS REQUIRED", "Please enter your card number or reference details to complete payment.");
                event.consume(); // Prevents dialog from closing/completing
            }
        });

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == payNowBtn) {
                String method = paymentMethodBox.getValue();
                movie.totalRevenue += totalPaid;

                for (String seat : selectedSeats) {
                    int r = seat.charAt(0) - 'A';
                    int c = Integer.parseInt(seat.substring(1)) - 1;
                    movie.occupiedSeats[r][c] = true;
                }

                TicketBooking booking = new TicketBooking("BK-" + (bookingIdCounter++), customerName, movie.title, selectedSeats, totalPaid, method);
                
                bookingLogQueue.enqueue(booking);
                undoStack.push(booking);

                refreshDashboard();
                showCustomAlert("PAYMENT SUCCESSFUL 💳", 
                        "Payment of $" + String.format("%.2f", totalPaid) + " received via " + method + "!\nTickets confirmed for " + customerName + ".");
            }
        });
    }

    private void openBookingHistoryModal() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Ticket Booking History");
        dialog.setHeaderText(null);

        DialogPane dp = dialog.getDialogPane();
        applyDarkDialogChrome(dp);

        VBox listLayout = new VBox(10);
        listLayout.setPadding(new Insets(12));

        Runnable renderBookings = new Runnable() {
            @Override
            public void run() {
                listLayout.getChildren().clear();
                ArrayList<TicketBooking> bookings = bookingLogQueue.getAll();
                if (bookings.isEmpty()) {
                    Label emptyLbl = new Label("No ticket bookings logged yet.");
                    emptyLbl.setTextFill(Color.web(MUTED));
                    listLayout.getChildren().add(emptyLbl);
                } else {
                    for (TicketBooking b : bookings) {
                        HBox cardBox = new HBox(10);
                        cardBox.setAlignment(Pos.CENTER_LEFT);
                        cardBox.setPadding(new Insets(10));
                        cardBox.setStyle("-fx-background-color: #1a1a20; -fx-background-radius: 8; -fx-border-color: " + BORDER_DARK + ";");

                        VBox infoBox = new VBox(4);
                        Label header = new Label(b.bookingId + " • " + b.customerName + " (" + b.timestamp + ")");
                        header.setTextFill(Color.WHITE);
                        header.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

                        Label details = new Label("Movie: " + b.movieTitle + " | Seats: " + b.seats + " | Paid: $" + String.format("%.2f", b.totalPaid) + " via " + b.paymentMethod);
                        details.setTextFill(Color.web(MUTED));

                        infoBox.getChildren().addAll(header, details);
                        HBox.setHgrow(infoBox, Priority.ALWAYS);

                        Button cancelBtn = createOutlineDarkCrimsonBtn("❌ Cancel");
                        cancelBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + CRIMSON + "; -fx-border-color: " + CRIMSON + "; -fx-border-radius: 6; -fx-cursor: hand;");
                        
                        cancelBtn.setOnAction(e -> {
                            Movie targetMovie = findMovieByTitle(b.movieTitle);
                            if (targetMovie != null) {
                                targetMovie.totalRevenue = Math.max(0, targetMovie.totalRevenue - b.totalPaid);
                                for (String seat : b.seats) {
                                    int r = seat.charAt(0) - 'A';
                                    int c = Integer.parseInt(seat.substring(1)) - 1;
                                    if (r >= 0 && r < targetMovie.rows && c >= 0 && c < targetMovie.cols) {
                                        targetMovie.occupiedSeats[r][c] = false;
                                    }
                                }
                            }
                            bookingLogQueue.removeBooking(b.bookingId);
                            refreshDashboard();
                            this.run();
                        });

                        cardBox.getChildren().addAll(infoBox, cancelBtn);
                        listLayout.getChildren().add(cardBox);
                    }
                }
            }
        };

        renderBookings.run();

        ScrollPane sp = new ScrollPane(listLayout);
        sp.setFitToWidth(true);
        sp.setPrefSize(520, 340);
        sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        dp.setContent(sp);
        dp.getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    /* =========================================================================
       5. STYLING & HELPER UTILITIES
       ========================================================================= */

    private Label formLabel(String text) {
        Label l = new Label(text);
        l.setTextFill(Color.web("#b0b0b8"));
        l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        return l;
    }

    private VBox createMetricCard(String title, Label valLabel) {
        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        t.setTextFill(Color.web(MUTED));

        valLabel.setFont(Font.font("Impact", 22));
        valLabel.setTextFill(Color.WHITE);

        VBox card = new VBox(4, t, valLabel);
        card.setPadding(new Insets(12, 18, 12, 18));
        card.setStyle("-fx-background-color: " + PANEL_DARK + "; -fx-background-radius: 10; " +
                      "-fx-border-color: " + BORDER_DARK + "; -fx-border-radius: 10;");
        return card;
    }

    private Button createDarkCrimsonThemeBtn(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: " + CRIMSON + "; -fx-text-fill: white; -fx-font-weight: bold; " +
                   "-fx-background-radius: 6; -fx-cursor: hand;");
        return b;
    }

    private Button createOutlineDarkCrimsonBtn(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-border-color: " + BORDER_DARK + "; " +
                   "-fx-border-radius: 6; -fx-background-radius: 6; -fx-cursor: hand;");
        return b;
    }

    private void styleTextField(TextField tf) {
        tf.setStyle("-fx-background-color: " + BG_DARK + "; -fx-text-fill: white; -fx-prompt-text-fill: " + MUTED + "; " +
                    "-fx-border-color: " + BORDER_DARK + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8;");
    }

    private void applyDarkDialogChrome(DialogPane dp) {
        dp.setStyle("-fx-background-color: " + PANEL_DARK + "; -fx-border-color: " + CRIMSON + "; -fx-border-width: 1.5;");
        dp.lookupAll(".label").forEach(node -> {
            if (node instanceof Label) {
                ((Label) node).setTextFill(Color.WHITE);
            }
        });
    }

    private void showCustomAlert(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("SYSTEM NOTICE");
        alert.setHeaderText(header);
        alert.setContentText(content);
        
        DialogPane dp = alert.getDialogPane();
        applyDarkDialogChrome(dp);
        
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}