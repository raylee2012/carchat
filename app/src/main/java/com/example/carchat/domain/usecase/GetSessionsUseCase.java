package com.example.carchat.domain.usecase;

import androidx.lifecycle.LiveData;
import com.example.carchat.domain.model.Session;
import java.util.List;

public interface GetSessionsUseCase {
    LiveData<List<Session>> execute();
}
