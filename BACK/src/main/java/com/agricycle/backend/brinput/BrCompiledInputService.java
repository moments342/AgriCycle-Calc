package com.agricycle.backend.brinput;

import com.agricycle.backend.record.OperationalRecord;
import com.agricycle.backend.record.OperationalRecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class BrCompiledInputService {

    private final OperationalRecordService operationalRecordService;
    private final BrCompiledInputCompiler compiler;

    public BrCompiledInputService(
            OperationalRecordService operationalRecordService,
            BrCompiledInputCompiler compiler
    ) {
        this.operationalRecordService = operationalRecordService;
        this.compiler = compiler;
    }

    @Transactional(readOnly = true)
    public BrCompiledInput getByOperationalRecord(UUID ownerId, UUID recordId) {
        OperationalRecord record = operationalRecordService.getByIdOwnedBy(ownerId, recordId);
        return compiler.compile(record);
    }
}
