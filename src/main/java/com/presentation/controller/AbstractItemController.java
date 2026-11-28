package com.presentation.controller;

import com.presentation.controller.item.ItemController;
import javafx.fxml.FXML;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public abstract class AbstractItemController<T> implements ItemController<T> {

    protected T infoDTOReference;

    @FXML
    public void initialize() {

        configureButtonActions();
    }

    protected abstract void configureButtonActions();

    protected final void fire(Consumer<T> callback) {

        if (callback != null) {

            callback.accept(infoDTOReference);
        }
    }

    protected final <U> void fire(U extraElement, BiConsumer<U, T> callback) {

        if (callback != null) {

            callback.accept(extraElement, infoDTOReference);
        }
    }
}
