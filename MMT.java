package com.example.memo;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;

public class MMT extends Application {

    public static class Transaction {
        private String day;
        private String time;
        private String type;
        private double amount;

        public Transaction(String day, String time, String type, double amount) {
            this.day = day;
            this.time = time;
            this.type = type;
            this.amount = amount;
        }

        public String getDay() { return day; }
        public String getTime() { return time; }
        public String getType() { return type; }
        public double getAmount() { return amount; }
    }

    private double balance = 0;
    private ObservableList<Transaction> transactions = FXCollections.observableArrayList();
    private Label balanceLabel = new Label("Balance: ₵0.00");
    private VBox balanceCard;
    private ToggleButton balanceToggleBtn;
    private String currentUser = "";
    private Transaction lastTransaction = null;

    @Override
    public void start(Stage stage) {

        // ---------------- LOGIN ----------------
        TextField username = new TextField();
        username.setPromptText("Username");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        TextField visiblePassword = new TextField();
        visiblePassword.setPromptText("Password");
        visiblePassword.setVisible(false);
        visiblePassword.setManaged(false);
        visiblePassword.textProperty().bindBidirectional(password.textProperty());

        CheckBox showPassword = new CheckBox("Show Password");
        showPassword.setOnAction(e -> {
            if(showPassword.isSelected()){
                visiblePassword.setVisible(true);
                visiblePassword.setManaged(true);
                password.setVisible(false);
                password.setManaged(false);
            } else {
                password.setVisible(true);
                password.setManaged(true);
                visiblePassword.setVisible(false);
                visiblePassword.setManaged(false);
            }
        });

        Button loginBtn = new Button("Login");
        Button registerBtn = new Button("Register");
        Button forgotBtn = new Button("Forgot Password?"); //  Forgot Password Button
        Label loginMsg = new Label();

        VBox loginLayout = new VBox(12,
                new Label("MMT Login"),
                username,
                password,
                visiblePassword,
                showPassword,
                loginBtn,
                registerBtn,
                forgotBtn, // button to layout
                loginMsg
        );
        loginLayout.setPadding(new Insets(30));
        loginLayout.setId("card");

        StackPane loginPane = new StackPane(loginLayout);
        loginPane.setStyle(
                "-fx-background-image: url('file:C:/Users/boama/Desktop/MMS/memo/src/main/resources/backgrn.png');" +
                        "-fx-background-size: cover;" +
                        "-fx-background-repeat: no-repeat;" +
                        "-fx-background-position: center;"
        );

        Scene loginScene = new Scene(loginPane, 400, 400); // Slightly adjusted height for new button
        loginScene.getStylesheets().add(getClass().getResource("/Theme.css").toExternalForm());

        // ---------------- DASHBOARD ----------------
        TextField amountField = new TextField();
        amountField.setPromptText("Enter amount");
        TextField searchField = new TextField();
        searchField.setPromptText("Search transactions...");

        balanceLabel.setId("balanceText");
        balanceCard = new VBox(balanceLabel);
        balanceCard.setId("card");
        balanceCard.setPadding(new Insets(20));
        balanceCard.setVisible(false);
        balanceCard.setManaged(false);

        Button depositBtn = new Button("Deposit");
        Button withdrawBtn = new Button("Withdraw");
        Button uploadBtn = new Button("Upload File");
        Button exportBtn = new Button("Export Transactions");
        Button undoBtn = new Button("Undo Last Transaction");
        balanceToggleBtn = new ToggleButton("Show Balance");

        Button transactionsBtn = new Button("Transactions");
        Button dailyBtn = new Button("Daily Net Flow");
        Button refreshBtn = new Button("Refresh Table");
        Button clearBtn = new Button("Clear Transactions");
        Button logoutBtn = new Button("Logout");

        TableView<Transaction> table = new TableView<>();
        TableColumn<Transaction, String> dayCol = new TableColumn<>("Day");
        dayCol.setCellValueFactory(new PropertyValueFactory<>("day"));
        TableColumn<Transaction, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(new PropertyValueFactory<>("time"));
        TableColumn<Transaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));
        TableColumn<Transaction, Double> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(new PropertyValueFactory<>("amount"));
        table.getColumns().addAll(dayCol, timeCol, typeCol, amountCol);

        table.setRowFactory(tv -> new TableRow<Transaction>() {
            @Override
            protected void updateItem(Transaction t, boolean empty) {
                super.updateItem(t, empty);
                if (t == null || empty) setStyle("");
                else if (t.getType().equalsIgnoreCase("Deposit"))
                    setStyle("-fx-background-color: rgba(127, 255, 212,0.5);");
                else if (t.getType().equalsIgnoreCase("Withdrawal"))
                    setStyle("-fx-background-color: rgba(255, 127, 127,0.5);");
                else setStyle("");
            }
        });

        ContextMenu tableMenu = new ContextMenu();
        MenuItem editItem = new MenuItem("Edit");
        MenuItem deleteItem = new MenuItem("Delete");
        editItem.setOnAction(e -> editTransaction(table));
        deleteItem.setOnAction(e -> deleteTransaction(table));
        tableMenu.getItems().addAll(editItem, deleteItem);
        table.setContextMenu(tableMenu);

        TextArea outputArea = new TextArea();
        outputArea.setEditable(false);
        outputArea.setId("card");
        outputArea.setPrefHeight(300);

        VBox balanceSection = new VBox(10, balanceCard, balanceToggleBtn);
        balanceSection.setPadding(new Insets(10));
        balanceSection.setId("card");

        HBox topControls = new HBox(15, depositBtn, withdrawBtn, uploadBtn, exportBtn, undoBtn);
        topControls.setPadding(new Insets(10));
        topControls.setStyle("-fx-alignment: center;");

        HBox bottomControls = new HBox(15, transactionsBtn, dailyBtn, refreshBtn, clearBtn, logoutBtn);
        bottomControls.setPadding(new Insets(10));
        bottomControls.setStyle("-fx-alignment: center;");

        HBox inputFields = new HBox(15, amountField, searchField);
        inputFields.setPadding(new Insets(10));
        inputFields.setStyle("-fx-alignment: center;");

        VBox tableSection = new VBox(10, table);
        tableSection.setPadding(new Insets(10));
        tableSection.setId("card");

        VBox dashboardLayout = new VBox(20, balanceSection, inputFields, topControls, tableSection, bottomControls, outputArea);
        dashboardLayout.setPadding(new Insets(20));
        dashboardLayout.setSpacing(15);
        dashboardLayout.setId("card");

        StackPane mainPane = new StackPane(dashboardLayout);
        mainPane.setStyle("-fx-background-image: url('file:C:/Users/boama/Desktop/MMS/memo/src/main/resources/backgrn.png'); -fx-background-size: cover; -fx-background-repeat: no-repeat; -fx-background-position: center;");

        Scene mainScene = new Scene(mainPane, 1000, 750);
        mainScene.getStylesheets().add(getClass().getResource("/Theme.css").toExternalForm());

        // ================= LOGIN LOGIC =================
        loginBtn.setOnAction(e -> {

            String user = username.getText().trim();
            String pass = password.getText().trim();

            if(user.isEmpty() || pass.isEmpty()){
                loginMsg.setText("Enter username and password");
                return;
            }

            if(authenticate(user, pass)){
                currentUser = user;

                transactions.clear();
                balance = 0;

                loadDailyTransactions(currentUser);

                updateBalanceCard();
                stage.setScene(mainScene);

                loginMsg.setText("");
            } else {
                loginMsg.setText("Invalid username or password");
            }
        });
        // Link the Forgot Password action
        forgotBtn.setOnAction(e -> showForgotPasswordDialog(stage));

        logoutBtn.setOnAction(e -> logout(stage, username, password, visiblePassword, showPassword, loginScene));

        // ================= BUTTON ACTIONS =================
        depositBtn.setOnAction(e -> handleTransaction(amountField, "Deposit", outputArea));
        withdrawBtn.setOnAction(e -> handleTransaction(amountField, "Withdrawal", outputArea));
        uploadBtn.setOnAction(e -> handleFileUpload(stage, outputArea));
        transactionsBtn.setOnAction(e -> {

            fileLoaded = false; //  EXIT FILE MODE

            loadTransactions(currentUser);
            table.setItems(transactions);

            updateBalanceCard();
        });
        dailyBtn.setOnAction(e -> handleDailyFlow(outputArea));
        refreshBtn.setOnAction(e -> {


                if(fileLoaded){
                    //  RESTORE ORIGINAL STATE
                    transactions.clear();
                    transactions.addAll(backupTransactions);

                    balance = backupBalance;

                    fileLoaded = false;

                    updateBalanceCard();
                    outputArea.setText("Uploaded file removed. System restored.");

                } else {
                    //  NORMAL MODE
                    table.getItems().clear();
                    outputArea.setText("Table cleared (data still  in system)");
                }
            });
        clearBtn.setOnAction(actionEvent -> clearAllTransactions(outputArea));
        balanceToggleBtn.setOnAction(actionEvent -> updateBalanceCard());
        exportBtn.setOnAction(e -> exportTransactions(stage, outputArea));
        undoBtn.setOnAction(e -> undoLastTransaction(outputArea));
        searchField.textProperty().addListener((obs, oldVal, newVal) -> filterTable(table, newVal));

        stage.setTitle("Mobile Transaction Trucker");
        stage.setScene(loginScene);
        stage.show();
    }

    private void loadDailyTransactions(String currentUser) {
    }

    // ================= NEW FEATURE: FORGOT PASSWORD =================
    private void showForgotPasswordDialog(Stage owner) {
        Stage dialog = new Stage();
        dialog.setTitle("Reset Password");
        dialog.initOwner(owner);

        TextField userField = new TextField();
        userField.setPromptText("Enter Username");
        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("Enter New Password");
        Button resetBtn = new Button("Confirm Reset");

        resetBtn.setOnAction(e -> {
            String username = userField.getText();
            String newPassword = newPassField.getText();
            File userFile = new File("users.txt");
            List<String> lines = new ArrayList<>();
            boolean found = false;
            try (BufferedReader br = new BufferedReader(new FileReader(userFile))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split(",");
                    if (parts[0].equals(username)) {
                        lines.add(username + "," + hashPassword(newPassword));
                        found = true;
                    } else {
                        lines.add(line);
                    }
                }
            } catch (IOException ex) { ex.printStackTrace(); }

            if (found) {
                try (BufferedWriter bw = new BufferedWriter(new FileWriter(userFile))) {
                    for (String l : lines) { bw.write(l); bw.newLine(); }
                } catch (IOException ex) { ex.printStackTrace(); }
                dialog.close();
            } else {
                userField.setPromptText("User not found!");
            }
        });

        VBox layout = new VBox(10, new Label("Reset your password"), userField, newPassField, resetBtn);
        layout.setPadding(new Insets(20));
        dialog.setScene(new Scene(layout, 300, 200));
        dialog.showAndWait();
    }

    // ================= EXISTING HELPER METHODS =================
    private void handleTransaction(TextField amountField, String type, TextArea outputArea){
        try{
            double amt = Double.parseDouble(amountField.getText());
            if(type.equals("Withdrawal") && amt > balance){ outputArea.setText("Insufficient funds"); return; }
            if(amt <= 0){ outputArea.setText("Invalid amount"); return; }
            LocalDateTime now = LocalDateTime.now();
            Transaction t = new Transaction(
                    now.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                    now.format(DateTimeFormatter.ofPattern("hh:mm a")),
                    type, amt
            );
            transactions.add(t);
            lastTransaction = t;
            if(type.equals("Deposit")) balance += amt;
            else balance -= amt;
            saveTransaction(t, currentUser);
            outputArea.setText(type + " successful");
            amountField.clear();
            updateBalanceCard();
        } catch(Exception e){ outputArea.setText("Invalid amount"); }
    }

    private void updateBalanceCard(){
        if(balanceToggleBtn.isSelected()){
            balanceLabel.setText("Balance: ₵" + String.format("%.2f", balance));
            balanceCard.setVisible(true);
            balanceCard.setManaged(true);
            balanceToggleBtn.setText("Hide Balance");
        } else {
            balanceCard.setVisible(false);
            balanceCard.setManaged(false);
            balanceToggleBtn.setText("Show Balance");
        }
    }

    private void loadTransactions(String username){
        transactions.clear();
        balance = 0;
        try(BufferedReader br = new BufferedReader(new FileReader(getUserTransactionFile(username)))){
            String line;
            while((line = br.readLine()) != null){
                String[] parts = line.split(",");
                Transaction t = new Transaction(parts[0], parts[1], parts[2], Double.parseDouble(parts[3]));
                transactions.add(t);
                if(parts[2].equalsIgnoreCase("Deposit")) balance += Double.parseDouble(parts[3]);
                else balance -= Double.parseDouble(parts[3]);
            }
        } catch(Exception ignored){}
    }

    private void handleDailyFlow(TextArea outputArea){
        Map<String, Double> map = new LinkedHashMap<>();
        for(Transaction t : transactions){
            map.put(t.getDay(), map.getOrDefault(t.getDay(),0.0) + (t.getType().equalsIgnoreCase("Deposit")? t.getAmount():-t.getAmount()));
        }
        StringBuilder sb = new StringBuilder("DAILY NET FLOW\n\n");
        for(String d : map.keySet()){
            sb.append(d).append(" : ₵").append(String.format("%.2f", map.get(d))).append("\n");
        }
        outputArea.setText(sb.toString());
    }

    private void editTransaction(TableView<Transaction> table){
        Transaction selected = table.getSelectionModel().getSelectedItem();
        if(selected == null) return;
        TextInputDialog amtDialog = new TextInputDialog(String.valueOf(selected.getAmount()));
        amtDialog.setTitle("Edit Transaction");
        amtDialog.setHeaderText("Edit Transaction Amount");
        amtDialog.setContentText("Enter new amount:");
        Optional<String> amtResult = amtDialog.showAndWait();
        amtResult.ifPresent(amtStr -> {
            try{
                double oldAmt = selected.getAmount();
                double newAmt = Double.parseDouble(amtStr);
                ChoiceDialog<String> typeDialog = new ChoiceDialog<>(selected.getType(),"Deposit","Withdrawal");
                typeDialog.setTitle("Edit Type");
                typeDialog.setHeaderText("Select Transaction Type:");
                typeDialog.setContentText("Type:");
                Optional<String> typeResult = typeDialog.showAndWait();
                typeResult.ifPresent(newType -> {
                    if(selected.getType().equalsIgnoreCase("Deposit")) balance -= oldAmt; else balance += oldAmt;
                    if(newType.equalsIgnoreCase("Deposit")) balance += newAmt; else balance -= newAmt;
                    transactions.remove(selected);
                    transactions.add(new Transaction(selected.getDay(),selected.getTime(),newType,newAmt));
                    updateBalanceCard();
                    saveAllTransactions();
                });
            }catch(Exception ignored){}
        });
    }

    private void deleteTransaction(TableView<Transaction> table){
        Transaction selected = table.getSelectionModel().getSelectedItem();
        if(selected == null) return;
        if(selected.getType().equalsIgnoreCase("Deposit")) balance -= selected.getAmount(); else balance += selected.getAmount();
        transactions.remove(selected);
        updateBalanceCard();
        saveAllTransactions();
    }

    private void logout(Stage stage, TextField username, PasswordField password, TextField visiblePassword, CheckBox showPassword, Scene loginScene){
        username.clear(); password.clear(); visiblePassword.clear(); showPassword.setSelected(false);
        password.setVisible(true); password.setManaged(true); visiblePassword.setVisible(false); visiblePassword.setManaged(false);
        balanceCard.setVisible(false); balanceCard.setManaged(false); balanceToggleBtn.setSelected(false); balanceToggleBtn.setText("Show Balance");
        transactions.clear(); balance = 0;
        stage.setScene(loginScene);
    }

    private void clearAllTransactions(TextArea outputArea){
        transactions.clear(); balance = 0; updateBalanceCard(); saveAllTransactions(); outputArea.setText("All transactions cleared");
    }

    private void exportTransactions(Stage stage, TextArea outputArea){
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Transactions"); fc.setInitialFileName(currentUser + "_transactions.csv");
        File file = fc.showSaveDialog(stage);
        if(file != null){
            try(BufferedWriter bw = new BufferedWriter(new FileWriter(file))){
                for(Transaction t : transactions){
                    bw.write(t.getDay() + "," + t.getTime() + "," + t.getType() + "," + t.getAmount() + "\n");
                }
                outputArea.setText("Transactions exported successfully");
            } catch(Exception ex){ outputArea.setText("Error exporting transactions"); }
        }
    }

    private void undoLastTransaction(TextArea outputArea){

        if(lastTransaction == null){
            outputArea.setText("No transaction to undo");
            return;
        }

        //  Reverse balance correctly
        if(lastTransaction.getType().equalsIgnoreCase("Deposit")){
            balance -= lastTransaction.getAmount();
        } else if(lastTransaction.getType().equalsIgnoreCase("Withdrawal")){
            balance += lastTransaction.getAmount();
        }

        //  Remove from table
        transactions.remove(lastTransaction);

        //  Save updated data (IMPORTANT)
        saveAllTransactions();

        //  Update UI
        updateBalanceCard();

        outputArea.setText("Last transaction undone");

        //  Prevent double undo
        lastTransaction = null;
    }

    private void filterTable(TableView<Transaction> table, String query){
        if(query.isEmpty()){ table.setItems(transactions); return; }
        ObservableList<Transaction> filtered = FXCollections.observableArrayList();
        for(Transaction t : transactions){
            if(t.getType().toLowerCase().contains(query.toLowerCase()) ||
                    t.getDay().toLowerCase().contains(query.toLowerCase()) ||
                    String.valueOf(t.getAmount()).contains(query)) filtered.add(t);
        }
        table.setItems(filtered);
    }

    private boolean authenticate(String user, String pass){
        try(BufferedReader br = new BufferedReader(new FileReader("users.txt"))){
            String line;
            while((line = br.readLine()) != null){
                String[] p = line.split(",");
                if(p[0].equals(user) && p[1].equals(hashPassword(pass))) return true;
            }
        } catch(Exception ignored){}
        return false;
    }

    private void registerUser(String user, String pass){
        try(BufferedWriter bw = new BufferedWriter(new FileWriter("users.txt", true))){
            bw.write(user + "," + hashPassword(pass)); bw.newLine();
        } catch(Exception ignored){}
    }

    private void saveTransaction(Transaction t, String username){
        try(BufferedWriter bw = new BufferedWriter(new FileWriter(getUserTransactionFile(username), true))){
            bw.write(t.getDay() + "," + t.getTime() + "," + t.getType() + "," + t.getAmount() + "\n");
        } catch(Exception ignored){}
    }

    private void saveAllTransactions(){
        try(BufferedWriter bw = new BufferedWriter(new FileWriter(getUserTransactionFile(currentUser)))){
            for(Transaction t : transactions){
                bw.write(t.getDay() + "," + t.getTime() + "," + t.getType() + "," + t.getAmount() + "\n");
            }
        } catch(Exception ignored){}
    }
    private boolean fileLoaded = false;
    private double balanceBeforeUpload = 0;
    private ObservableList<Transaction> backupTransactions = FXCollections.observableArrayList();
    private double backupBalance = 0;
    private double uploadedBalance = 0;
    private boolean isViewingUploadedFile = false;


    private void handleFileUpload(Stage stage, TextArea outputArea){
        FileChooser fc = new FileChooser();
        File file = fc.showOpenDialog(stage);
        if(file == null) return;

        try(BufferedReader br = new BufferedReader(new FileReader(file))){

            //  FULL BACKUP
            backupTransactions = FXCollections.observableArrayList(transactions);
            backupBalance = balance;

            fileLoaded = true;

            transactions.clear();
            balance = 0; // IMPORTANT: reset before loading file

            String line;
            while((line = br.readLine()) != null){
                String[] parts = line.split(",");
                Transaction t = new Transaction(parts[0], parts[1], parts[2], Double.parseDouble(parts[3]));
                transactions.add(t);

                if(parts[2].equalsIgnoreCase("Deposit"))
                    balance += Double.parseDouble(parts[3]);
                else
                    balance -= Double.parseDouble(parts[3]);
            }

            updateBalanceCard();
            outputArea.setText("File loaded into system");

        } catch(Exception e){
            outputArea.setText("Error reading file");
        }
    }

    private String getUserTransactionFile(String username){

        //  Get current date
        LocalDateTime now = LocalDateTime.now();

        String year = String.valueOf(now.getYear());
        String month = String.format("%02d", now.getMonthValue());
        String day = String.format("%02d", now.getDayOfMonth());

        //  Build folder path: transactions/Kwame/2026/03
        String folderPath = "transactions/" + username + "/" + year + "/" + month;

        File folder = new File(folderPath);

        //  Create directories if they don't exist
        if(!folder.exists()){
            folder.mkdirs();
        }

        //  File: 28.csv
        return folderPath + "/" + day + ".csv";
    }
    private String hashPassword(String password){
        try{ MessageDigest md = MessageDigest.getInstance("SHA-256"); byte[] hash = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder(); for(byte b:hash) sb.append(String.format("%02x",b)); return sb.toString();
        } catch(NoSuchAlgorithmException e){ return password; }
    }

    public static void main(String[] args){ launch(); }
}
