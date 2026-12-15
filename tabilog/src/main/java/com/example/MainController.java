package com.example;

import java.util.List;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;

public class MainController {

    private static final String AI_MODEL = "gemini-2.5-flash-lite";

    private static final List<String> PREFECTURES = List.of(
            "北海道",
            "青森県", "岩手県", "宮城県", "秋田県", "山形県", "福島県",
            "茨城県", "栃木県", "群馬県", "埼玉県", "千葉県", "東京都", "神奈川県",
            "新潟県", "富山県", "石川県", "福井県", "山梨県", "長野県", "岐阜県",
            "静岡県", "愛知県", "三重県", "滋賀県", "京都府", "大阪府", "兵庫県",
            "奈良県", "和歌山県", "鳥取県", "島根県", "岡山県", "広島県", "山口県",
            "徳島県", "香川県", "愛媛県", "高知県", "福岡県", "佐賀県", "長崎県",
            "熊本県", "大分県", "宮崎県", "鹿児島県", "沖縄県"
    );

    @FXML
    private ComboBox<String> prefectureComboBox;

    @FXML
    private Button searchButton;

    @FXML
    private Button clearButton;

    @FXML
    private Button favoriteButton;

    @FXML
    private TextArea outputArea;

    @FXML
    private ListView<String> favoriteListView;

    private final ObservableList<String> favoriteItems = FXCollections.observableArrayList();
    private GoogleAiGeminiChatModel gemini;

    private String lastSearchedPrefecture;
    private String lastAiResponse;
    private String lastAppendedFavorite;

    @FXML
    private void initialize() {
        gemini = GoogleAiGeminiChatModel.builder()
                .apiKey(System.getenv("GEMINI_AI_KEY"))
                .modelName(AI_MODEL)
                .build();

        prefectureComboBox.getItems().addAll(PREFECTURES);
        prefectureComboBox.getSelectionModel().selectFirst();

        favoriteListView.setItems(favoriteItems);

        // 選択したお気に入りを直前までの履歴を残したまま追記表示
        favoriteListView.getSelectionModel().selectedItemProperty().addListener((_, _, selectedItem) -> {
            if (selectedItem != null && !selectedItem.isBlank()) {
                if (!selectedItem.equals(lastAppendedFavorite)) {
                    appendToOutput("【選択したお気に入り】\n" + selectedItem);
                    lastAppendedFavorite = selectedItem;
                }
            }
        });

        searchButton.setOnAction(_ -> {
            String selected = prefectureComboBox.getValue();
            if (selected == null || selected.isBlank()) {
                return;
            }

            String regionName = normalizeRegionName(selected);
            String label = regionName + "の観光スポット";

            appendToOutput(label);

            String prompt = label + "1件について、「場所」と「おすすめ理由」を、1行ずつの文章で返して。";
            String aiText = gemini.chat(UserMessage.from(prompt)).aiMessage().text().trim();
            appendToOutput(aiText);

            lastSearchedPrefecture = regionName;
            lastAiResponse = aiText;
            lastAppendedFavorite = null;
        });

        clearButton.setOnAction(_ -> {
            outputArea.clear();
            lastAppendedFavorite = null;
        });

        favoriteButton.setOnAction(_ -> handleAddFavorite());
    }

    private void appendToOutput(String text) {
        if (!outputArea.getText().isEmpty()) {
            outputArea.appendText("\n");
        }
        outputArea.appendText(
            text);
    }

    private void handleAddFavorite() {
        if (lastSearchedPrefecture == null || lastAiResponse == null || lastAiResponse.isBlank()) {
            return;
        }

        String summary = formatFavoriteEntry(lastSearchedPrefecture, lastAiResponse);
        if (!favoriteItems.contains(summary)) {
            favoriteItems.add(summary);
            favoriteListView.getSelectionModel().select(summary);
        }
    }

    private String formatFavoriteEntry(String prefecture, String aiText) {
        String singleLineReason = aiText.replaceAll("\\R+", " / ").trim();
        return "[" + prefecture + "] " + singleLineReason;
    }

    private String normalizeRegionName(String prefecture) {
        return switch (prefecture) {
            case "北海道", "東京都", "京都府", "大阪府" -> prefecture;
            default -> prefecture.endsWith("県") ? prefecture : prefecture + "県";
        };
    }
}