package com.presentation.component.notification;

import com.enums.ToastNotificationType;
import io.github.palexdev.materialfx.controls.MFXButton;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.presentation.constants.ControllerConstants.ToastNotificationControllerConstants.TOAST_PROGRESS_BAR_WIDTH_VALUE_ON_FINISH;
import static com.presentation.constants.ControllerConstants.ToastNotificationControllerConstants.TOAST_PROGRESS_BAR_WIDTH_VALUE_ON_START;
import static com.presentation.constants.CssStylesStrings.*;
import static com.presentation.constants.HelperConstants.ToastNotificationHelperConstant.TOAST_NOTIFICATION_DURATION_IN_SECONDS;
import static com.presentation.constants.StringResource.ToastNotificationMessage.TOAST_NOTIFICATION_TITLE_FAILED;
import static com.presentation.constants.StringResource.ToastNotificationMessage.TOAST_NOTIFICATION_TITLE_SUCCESSFUL;
import static com.presentation.support.control.UIBasicComponents.*;
import static com.presentation.support.notification.ToastNotificationHelper.generateTimelineInstance;
import static com.presentation.support.view.VisibilityHelper.setNodeAsVisible;

@Component
@RequiredArgsConstructor
public class ToastNotificationController {

    @FXML
    private Region
            toast_notification_region_icon,
            toast_progress_bar;

    @FXML
    private Circle toast_notification_icon_background_circle;

    @FXML
    private Label
            toast_title,
            toast_message;

    @FXML
    private MFXButton toast_close_button;

    @FXML
    private VBox toast_progress_container;

    public void configureAndShowOnScreen(String message, AnchorPane anchorPane, Node node, ToastNotificationType notificationType) {

        Timeline timeline = generateTimelineInstance(
                toast_progress_bar,
                TOAST_PROGRESS_BAR_WIDTH_VALUE_ON_START,
                TOAST_NOTIFICATION_DURATION_IN_SECONDS,
                TOAST_PROGRESS_BAR_WIDTH_VALUE_ON_FINISH
        );

        List<Node> nodes = List.of(toast_notification_region_icon, toast_notification_icon_background_circle, toast_progress_bar);
        List<String> stylesForSuccessfulOperation = List.of(TOAST_NOTIFICATION_SUCCESSFUL_ICON, TOAST_NOTIFICATION_SUCCESSFUL_CIRCLE, TOAST_NOTIFICATION_PROGRESS_BAR_SUCCESSFUL);
        List<String> stylesForFailedOperation = List.of(TOAST_NOTIFICATION_FAILED_ICON, TOAST_NOTIFICATION_FAILED_CIRCLE, TOAST_NOTIFICATION_PROGRESS_BAR_FAILED);

        switch (notificationType) {

            case SUCCESSFUL -> {

                setTextOnLabel(toast_title, TOAST_NOTIFICATION_TITLE_SUCCESSFUL);

                Map<Node, String> map = generateMap(nodes, stylesForSuccessfulOperation);

                setStylesOnNodeMap(map);
            }

            case FAILED -> {

                setTextOnLabel(toast_title, TOAST_NOTIFICATION_TITLE_FAILED);

                Map<Node, String> map = generateMap(nodes, stylesForFailedOperation);

                setStylesOnNodeMap(map);
            }
        }

        setTextOnLabel(toast_message, message);

        configureToastCloseButton(anchorPane, node, timeline);
        setNodeAsVisible(toast_progress_container);
        timeline.setOnFinished(_ -> anchorPane.getChildren().remove(node));
        timeline.play();
    }

    private void configureToastCloseButton(AnchorPane anchorPane, Node node, Timeline timeline) {

        toast_close_button.setOnAction(_ -> {

                    anchorPane.getChildren().remove(node);
                    timeline.stop();
                }
        );
    }
}
