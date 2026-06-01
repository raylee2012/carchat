package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import android.content.Context;

import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.FunctionCallUseCase;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class FloatingChatViewModelTest {

    @Mock
    private Context context;
    @Mock
    private FunctionCallUseCase functionCallUseCase;
    @Mock
    private VehicleState vehicleState;

    private FloatingChatViewModel viewModel;

    @Before
    public void setup() {
        MockitoAnnotations.openMocks(this);
        viewModel = new FloatingChatViewModel(context, functionCallUseCase, vehicleState);
    }

    @Test
    public void shouldInjectNaviConfirm_requiresNavigationChangeInCurrentTurn() {
        when(vehicleState.hasNavi()).thenReturn(true);
        when(vehicleState.hasCoordinates()).thenReturn(true);
        when(vehicleState.getDestination()).thenReturn("机场");
        when(vehicleState.getNavigationChangeVersion()).thenReturn(3);

        assertFalse(viewModel.shouldInjectNaviConfirm(3));
        assertTrue(viewModel.shouldInjectNaviConfirm(2));
    }
}
