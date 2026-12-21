package se.kth.awad.bookdatabase.view;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import se.kth.awad.bookdatabase.Controller.BookDBController;
import se.kth.awad.bookdatabase.model.SearchMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class BooksPaneSearchTest {

    private static class RecordingBooksPane extends BooksPane {
        String lastMessage;
        Alert.AlertType lastType;

        @Override
        public void showAlertAndWait(String msg, Alert.AlertType type) {
            lastMessage = msg;
            lastType = type;
        }
    }

    @BeforeAll
    static void initToolkit() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(latch::countDown);
        latch.await();
    }

    private static Object getField(Object target, String name) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    @SuppressWarnings("unchecked")
    private static void searchRating(RecordingBooksPane pane, TextField field, Button button, ComboBox<SearchMode> combo, String text) throws Exception {
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                combo.setValue(SearchMode.Rating);
                field.setText(text);
                button.fire();
            } catch (Throwable t) {
                thrown.set(t);
            } finally {
                done.countDown();
            }
        });
        done.await();
        if (thrown.get() != null) {
            if (thrown.get() instanceof Exception e) {
                throw e;
            }
            throw new RuntimeException(thrown.get());
        }
    }

    @Test
    void nonNumericRatingShowsAlertInsteadOfThrowing() throws Exception {
        RecordingBooksPane pane = new RecordingBooksPane();
        BookDBController controller = mock(BookDBController.class);
        pane.setController(controller);
        TextField field = (TextField) getField(pane, "searchField");
        Button button = (Button) getField(pane, "searchButton");
        @SuppressWarnings("unchecked")
        ComboBox<SearchMode> combo = (ComboBox<SearchMode>) getField(pane, "searchModeBox");

        searchRating(pane, field, button, combo, "not-a-number");

        verify(controller, never()).onSearchSelected(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
        assertNotNull(pane.lastMessage, "expected a user-facing alert for invalid rating input");
        assertEquals(Alert.AlertType.WARNING, pane.lastType);
    }

    @Test
    void validRatingStillSearches() throws Exception {
        RecordingBooksPane pane = new RecordingBooksPane();
        BookDBController controller = mock(BookDBController.class);
        pane.setController(controller);
        TextField field = (TextField) getField(pane, "searchField");
        Button button = (Button) getField(pane, "searchButton");
        @SuppressWarnings("unchecked")
        ComboBox<SearchMode> combo = (ComboBox<SearchMode>) getField(pane, "searchModeBox");

        searchRating(pane, field, button, combo, "4");

        verify(controller).onSearchSelected("4.0", SearchMode.Rating);
        assertNull(pane.lastMessage);
    }
}
