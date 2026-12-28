package lostfound.ui.claim;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import lostfound.app.Session;
import lostfound.exception.AppException;
import lostfound.model.Claim;
import lostfound.model.ClaimStatus;
import lostfound.model.PickupSlot;
import lostfound.model.SlotStatus;
import lostfound.service.ClaimService;
import lostfound.service.PickupService;
import lostfound.ui.common.MainShell;

public class ClaimDetailsView {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MainShell shell;
    private final ClaimService service = new ClaimService();
    private final PickupService pickupService = new PickupService();
    private final int claimId;

    private final VBox box = new VBox(14);
    private final ScrollPane scroll = new ScrollPane(box);
    private final TextArea reasonArea = new TextArea();
    private final Label message = new Label();

    private final List<LocalDateTime> pending = new ArrayList<>();

    public ClaimDetailsView(MainShell shell, int claimId) {
        this.shell = shell;
        this.claimId = claimId;

        box.setPadding(new Insets(28));
        box.setStyle("-fx-background-color: #f5f5f0;");

        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-background: transparent;"
                + "-fx-border-color: transparent;"
        );

        reasonArea.setPromptText("Reason for your decision (required)");
        reasonArea.setPrefRowCount(3);
        reasonArea.setWrapText(true);
        styleArea(reasonArea);

        message.setWrapText(true);
        message.setStyle("-fx-text-fill: #b94a48; -fx-font-size: 13px;");

        load();
    }

    public ScrollPane getRoot() {
        return scroll;
    }

    // Builds the whole screen again; called at start and after most actions.
    private void load() {
        box.getChildren().clear();
        reasonArea.clear();
        message.setText("");
        pending.clear();

        Button back = new Button("← Back to claims");
        back.setStyle(
                "-fx-background-color: transparent;"
                + "-fx-text-fill: #536477;"
                + "-fx-font-size: 13px;"
                + "-fx-padding: 6 0;"
                + "-fx-cursor: hand;"
        );
        back.setOnAction(e -> shell.showClaims());

        box.getChildren().add(back);

        try {
            Claim c = service.open(claimId);
            boolean asFinder = c.getFinderId() == Session.get().getUser().getId();
            show(c, asFinder);

        } catch (AppException ex) {
            message.setText(ex.getMessage());
            box.getChildren().add(message);
        }
    }

    private void show(Claim c, boolean asFinder) {
        int myId = Session.get().getUser().getId();

        boolean asAdmin = Session.get().getUser().isAdmin()
                && c.getFinderId() != myId
                && c.getClaimantId() != myId;

        Label heading = new Label("Claim on: " + c.getFoundReportTitle());
        heading.setWrapText(true);
        heading.setStyle(
                "-fx-font-size: 25px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        Label status = new Label(c.getStatus().toString());
        status.setStyle(
                "-fx-background-color: " + ClaimsView.colorFor(c.getStatus()) + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 6 12;"
                + "-fx-background-radius: 10;"
        );

        VBox header = new VBox(10, heading, status);
        header.setPadding(new Insets(20));
        header.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 12;"
        );

        box.getChildren().add(header);

        VBox information = new VBox(12);
        information.setPadding(new Insets(20));
        information.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 12;"
        );

        box.getChildren().add(information);

        addLine(information, "Submitted", format(c.getCreatedAt()));
        addLine(information, "Claimant", c.getClaimantName());
        addLine(information, "Finder", c.getFinderName());
        addLine(information, "Question", c.getVerificationQuestion());
        addLine(
                information,
                asFinder || asAdmin ? "Claimant's answer" : "Your answer",
                c.getVerificationAnswer()
        );

        if (asFinder || asAdmin) {
            addLine(information, "Expected answer", c.getExpectedAnswer());

            String expected = c.getExpectedAnswer() == null
                    ? ""
                    : c.getExpectedAnswer().trim();

            boolean same = c.getVerificationAnswer().trim()
                    .equalsIgnoreCase(expected);

            Label hint = new Label(
                    same
                    ? "The verification answers match."
                    : "The verification answers do not match."
            );

            hint.setWrapText(true);
            hint.setStyle(
                    "-fx-font-weight: bold;"
                    + "-fx-text-fill: " + (same ? "#66896a" : "#b94a48") + ";"
            );

            information.getChildren().add(hint);
        }

        addLine(information, "Ownership explanation", c.getOwnershipExplanation());
        addLine(information, "Identifying details", c.getIdentifyingDetails());
        addLine(information, "Reason for escalation", c.getAppealReason());
        addLine(information, "Decision reason", c.getDecisionReason());

        if (c.getDecisionDate() != null) {
            addLine(information, "Decision date", format(c.getDecisionDate()));
        }

        if (c.isAutoRejected()) {
            addNote(c.getStatus() == ClaimStatus.ESCALATED
                    ? "This claim was sent to the admin for review."
                    : "This claim was closed automatically because another claim was approved, without a review.");
        }

        // Claimant: a claim closed without a review can be sent to the admin.
        if (!asFinder && c.canEscalate()) {
            reasonArea.setPromptText("Why should the admin review your claim? (required)");

            Button escalate = styledButton("Ask the admin to review", "#c58b4b");
            escalate.setOnAction(e -> escalate());

            addActionSection(reasonArea, escalate);
        }

        // Admin: decides an escalated claim.
        if (asAdmin && c.getStatus() == ClaimStatus.ESCALATED) {
            reasonArea.setPromptText("Reason for your decision (required)");

            Button approve = styledButton("Approve", "#829b83");
            Button reject = styledButton("Reject (final)", "#b94a48");

            approve.setOnAction(e -> adminApprove());
            reject.setOnAction(e -> adminReject());

            addActionSection(reasonArea, new HBox(10, approve, reject));
        }

        // Finder: reviews a claim.
        if (asFinder && c.getStatus() == ClaimStatus.UNDER_REVIEW) {
            reasonArea.setPromptText("Reason for your decision (required)");

            Button approve = styledButton("Approve", "#829b83");
            Button reject = styledButton("Reject", "#b94a48");

            approve.setOnAction(e -> approve());
            reject.setOnAction(e -> reject());

            addActionSection(reasonArea, new HBox(10, approve, reject));
        }

        if (c.getStatus() == ClaimStatus.APPROVED) {
            addPickupSection(c, asFinder);
        }

        if (asFinder && c.getStatus() == ClaimStatus.APPROVED) {
            PickupSlot booked = bookedSlot(c.getId());

            if (booked == null) {
                addNote("Waiting for the claimant to book a pickup time.");

            } else if (booked.getSlotStart().isAfter(LocalDateTime.now())) {
                addNote(
                        "You can confirm the handover from the booked pickup time: "
                        + format(booked.getSlotStart()) + "."
                );

            } else {
                Button handover = styledButton("Confirm handover", "#263449");
                handover.setOnAction(e -> handover());

                box.getChildren().add(handover);
            }
        }

        if (!asFinder && !asAdmin
                && c.getStatus().canMoveTo(ClaimStatus.WITHDRAWN)) {

            Button withdraw = styledButton("Withdraw claim", "#929b96");
            withdraw.setOnAction(e -> withdraw());

            box.getChildren().add(withdraw);
        }

        box.getChildren().add(message);
    }

    // ---------- pickup section ----------

    private void addPickupSection(Claim c, boolean asFinder) {
        Label heading = new Label("Pickup arrangements");
        heading.setStyle(
                "-fx-font-size: 19px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        VBox pickupCard = new VBox(12);
        pickupCard.setPadding(new Insets(20));
        pickupCard.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 12;"
        );

        pickupCard.getChildren().add(heading);
        box.getChildren().add(pickupCard);

        List<PickupSlot> slots;

        try {
            slots = pickupService.slotsFor(c.getId());

        } catch (AppException ex) {
            Label error = new Label(ex.getMessage());
            error.setWrapText(true);
            error.setStyle("-fx-text-fill: #b94a48;");
            pickupCard.getChildren().add(error);
            return;
        }

        boolean any = false;

        for (PickupSlot s : slots) {
            if (s.getStatus() == SlotStatus.CANCELLED) {
                continue;
            }

            any = true;
            pickupCard.getChildren().add(slotRow(s, asFinder));
        }

        if (!any) {
            Label empty = new Label(asFinder
                    ? "No pickup times yet. Add the times when you can hand the item over."
                    : "The finder has not set pickup times yet."
            );

            empty.setWrapText(true);
            empty.setStyle("-fx-text-fill: #82908b; -fx-font-size: 13px;");

            pickupCard.getChildren().add(empty);
        }

        if (asFinder) {
            pickupCard.getChildren().add(buildOfferForm());
        }
    }

    private HBox slotRow(PickupSlot s, boolean asFinder) {
        Label when = new Label(
                s.getSlotStart().format(FORMAT) + "   " + s.getStatus()
        );
        when.setStyle("-fx-font-size: 13px; -fx-text-fill: #536477;");

        HBox row = new HBox(10, when);
        row.setAlignment(Pos.CENTER_LEFT);

        if (!asFinder && s.getStatus() == SlotStatus.AVAILABLE) {
            Button book = styledButton("Book", "#263449");
            book.setOnAction(e -> book(s.getId()));
            row.getChildren().add(book);
        }

        if (asFinder) {
            if (s.getStatus() == SlotStatus.BOOKED
                    && s.getSlotStart().isBefore(LocalDateTime.now())) {

                Button noShow = styledButton("No-show", "#b94a48");
                noShow.setOnAction(e -> noShow(s.getId()));
                row.getChildren().add(noShow);
            }

            if (s.getStatus().canMoveTo(SlotStatus.CANCELLED)) {
                Button cancel = styledButton("Cancel", "#929b96");
                cancel.setOnAction(e -> cancelSlot(s.getId()));
                row.getChildren().add(cancel);
            }
        }

        return row;
    }

    private VBox buildOfferForm() {
        Label title = new Label("Add pickup times");
        title.setStyle(
                "-fx-font-size: 15px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        DatePicker datePicker = new DatePicker();
        datePicker.setPromptText("Date");
        datePicker.setEditable(false);

        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);

                if (date != null && date.isBefore(LocalDate.now())) {
                    setDisable(true);
                    setStyle("-fx-background-color: #eeeeee; -fx-text-fill: #aaaaaa;");
                }
            }
        });

        ComboBox<String> timeBox = new ComboBox<>();

        for (int h = 8; h <= 20; h++) {
            timeBox.getItems().add(String.format("%02d:00", h));
            timeBox.getItems().add(String.format("%02d:30", h));
        }

        timeBox.setPromptText("Time");

        styleComboBox(timeBox);
        styleDatePicker(datePicker);

        VBox pendingBox = new VBox(7);

        Button add = styledButton("Add time", "#263449");

        add.setOnAction(e -> {
            if (datePicker.getValue() == null || timeBox.getValue() == null) {
                message.setText("Choose a date and a time.");
                return;
            }

            LocalDateTime t = LocalDateTime.of(
                    datePicker.getValue(),
                    LocalTime.parse(timeBox.getValue())
            );

            if (!t.isAfter(LocalDateTime.now())) {
                message.setText("This time has already passed. Choose a later time.");
                return;
            }

            if (pending.contains(t)) {
                message.setText("This time is already in the list.");
                return;
            }

            pending.add(t);
            message.setText("");
            refreshPending(pendingBox);
        });

        Button save = styledButton("Save pickup times", "#829b83");
        save.setOnAction(e -> savePending());

        VBox form = new VBox(
                10,
                title,
                new HBox(10, datePicker, timeBox, add),
                pendingBox,
                save
        );

        form.setPadding(new Insets(14, 0, 0, 0));

        return form;
    }

    private void refreshPending(VBox pendingBox) {
        pendingBox.getChildren().clear();

        if (pending.isEmpty()) {
            return;
        }

        Label heading = new Label("Times to save");
        heading.setStyle("-fx-font-weight: bold; -fx-text-fill: #263449;");

        pendingBox.getChildren().add(heading);

        for (LocalDateTime t : new ArrayList<>(pending)) {
            Label time = new Label(t.format(FORMAT));
            time.setStyle("-fx-text-fill: #536477; -fx-font-size: 13px;");

            Button remove = new Button("Remove");
            remove.setStyle(
                    "-fx-background-color: #f2e9e7;"
                    + "-fx-text-fill: #b94a48;"
                    + "-fx-background-radius: 7;"
                    + "-fx-padding: 6 10;"
                    + "-fx-cursor: hand;"
            );

            remove.setOnAction(e -> {
                pending.remove(t);
                refreshPending(pendingBox);
            });

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            HBox row = new HBox(10, time, spacer, remove);
            row.setAlignment(Pos.CENTER_LEFT);

            pendingBox.getChildren().add(row);
        }
    }

    // ---------- actions ----------

    private void savePending() {
        try {
            pickupService.offer(claimId, new ArrayList<>(pending));
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void book(int slotId) {
        try {
            pickupService.book(slotId);
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void cancelSlot(int slotId) {
        if (!confirm("Cancel this pickup time?")) {
            return;
        }

        try {
            pickupService.cancelSlot(slotId);
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void noShow(int slotId) {
        if (!confirm("Mark this pickup as a no-show?")) {
            return;
        }

        try {
            boolean expired = pickupService.markNoShow(slotId);
            load();

            if (expired) {
                new Alert(
                        Alert.AlertType.INFORMATION,
                        "The claim expired after two missed pickups. The item is open for claims again."
                ).showAndWait();
            }

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void approve() {
        try {
            service.approve(claimId, reasonArea.getText());
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void reject() {
        if (!confirm("Reject this claim?")) {
            return;
        }

        try {
            service.reject(claimId, reasonArea.getText());
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void handover() {
        if (!confirm(
                "Confirm that you handed the item to the claimant? This cannot be undone."
        )) {
            return;
        }

        try {
            service.confirmHandover(claimId);
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void withdraw() {
        if (!confirm("Withdraw your claim?")) {
            return;
        }

        try {
            service.withdraw(claimId);
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void escalate() {
        if (!confirm("Send this claim to the admin for review? You can only do this once.")) {
            return;
        }

        try {
            service.escalate(claimId, reasonArea.getText());
            load();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    // After an admin decision the claim is no longer escalated, so go back to the queue.
    private void adminApprove() {
        if (!confirm(
                "Approve this claim? If another claim is already approved for this item, it will be overridden."
        )) {
            return;
        }

        try {
            service.adminApprove(claimId, reasonArea.getText());
            shell.showEscalations();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void adminReject() {
        if (!confirm("Reject this claim? The decision is final.")) {
            return;
        }

        try {
            service.adminReject(claimId, reasonArea.getText());
            shell.showEscalations();

        } catch (AppException ex) {
            message.setText(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    private boolean confirm(String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text);
        Optional<ButtonType> answer = alert.showAndWait();

        return answer.isPresent() && answer.get() == ButtonType.OK;
    }

    private void addLine(VBox parent, String name, String value) {
        if (value == null || value.isBlank()) {
            return;
        }

        Label label = new Label(name);
        label.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #82908b;"
        );

        Label content = new Label(value);
        content.setWrapText(true);
        content.setStyle(
                "-fx-font-size: 14px;"
                + "-fx-text-fill: #263449;"
        );

        VBox line = new VBox(4, label, content);
        parent.getChildren().add(line);
    }

    private void addNote(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setPadding(new Insets(12));
        label.setStyle(
                "-fx-text-fill: #536477;"
                + "-fx-font-size: 13px;"
                + "-fx-background-color: #e9eee6;"
                + "-fx-background-radius: 9;"
        );

        box.getChildren().add(label);
    }

    private void addActionSection(TextArea reason, javafx.scene.Node actions) {
        VBox section = new VBox(12);
        section.setPadding(new Insets(18));
        section.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: #e6e9e2;"
                + "-fx-border-radius: 12;"
        );

        Label heading = new Label("Your action");
        heading.setStyle(
                "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #263449;"
        );

        section.getChildren().addAll(heading, reason, actions);
        box.getChildren().add(section);
    }

    private String format(LocalDateTime t) {
        return t == null ? "" : t.format(FORMAT);
    }

    private Button styledButton(String text, String color) {
        Button button = new Button(text);

        button.setStyle(
                "-fx-background-color: " + color + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
                + "-fx-padding: 9 16;"
                + "-fx-cursor: hand;"
        );

        return button;
    }

    private void styleArea(TextArea area) {
        area.setStyle(
                "-fx-control-inner-background: #f8f9f6;"
                + "-fx-background-color: #f8f9f6;"
                + "-fx-border-color: #dce2d9;"
                + "-fx-border-radius: 8;"
                + "-fx-background-radius: 8;"
                + "-fx-font-size: 13px;"
        );
    }

    private void styleComboBox(ComboBox<String> comboBox) {
        comboBox.setStyle(
                "-fx-background-color: #f8f9f6;"
                + "-fx-border-color: #dce2d9;"
                + "-fx-border-radius: 8;"
                + "-fx-background-radius: 8;"
        );
    }

    private void styleDatePicker(DatePicker datePicker) {
        datePicker.setStyle(
                "-fx-background-color: #f8f9f6;"
                + "-fx-border-color: #dce2d9;"
                + "-fx-border-radius: 8;"
                + "-fx-background-radius: 8;"
        );
    }

    private PickupSlot bookedSlot(int claimId) {
        try {
            for (PickupSlot s : pickupService.slotsFor(claimId)) {
                if (s.getStatus() == SlotStatus.BOOKED) {
                    return s;
                }
            }

        } catch (AppException ex) {
            return null;
        }

        return null;
    }
}