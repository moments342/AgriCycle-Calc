package com.agricycle.backend.brinput;

import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrCompiledInputServiceTest {

    @Mock
    private OperationalRecordService operationalRecordService;

    @Mock
    private BrCompiledInputCompiler compiler;

    @InjectMocks
    private BrCompiledInputService brCompiledInputService;

    @Test
    void getByOperationalRecordShouldLoadOwnedRecordAndCompileIt() {
        UUID ownerId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();
        OperationalRecord record = org.mockito.Mockito.mock(OperationalRecord.class);
        BrCompiledInput compiledInput = org.mockito.Mockito.mock(BrCompiledInput.class);

        when(operationalRecordService.getByIdOwnedBy(ownerId, recordId)).thenReturn(record);
        when(compiler.compile(record)).thenReturn(compiledInput);

        BrCompiledInput result = brCompiledInputService.getByOperationalRecord(ownerId, recordId);

        assertThat(result).isSameAs(compiledInput);
        verify(operationalRecordService).getByIdOwnedBy(ownerId, recordId);
        verify(compiler).compile(record);
    }
}
