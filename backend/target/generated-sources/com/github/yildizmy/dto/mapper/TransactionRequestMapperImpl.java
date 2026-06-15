package com.github.yildizmy.dto.mapper;

import com.github.yildizmy.domain.entity.Transaction;
import com.github.yildizmy.dto.request.TransactionRequest;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-06-15T21:43:23+0800",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.46.0.v20260407-0427, environment: Java 21.0.10 (Eclipse Adoptium)"
)
@Component
public class TransactionRequestMapperImpl extends TransactionRequestMapper {

    @Override
    public Transaction toTransaction(TransactionRequest dto) {
        if ( dto == null ) {
            return null;
        }

        Transaction transaction = new Transaction();

        if ( dto.getCreatedAt() != null ) {
            transaction.setCreatedAt( dto.getCreatedAt() );
        }
        else {
            transaction.setCreatedAt( java.time.Instant.now() );
        }
        transaction.setAmount( dto.getAmount() );
        transaction.setDescription( dto.getDescription() );
        transaction.setIdempotencyKey( dto.getIdempotencyKey() );

        transaction.setStatus( com.github.yildizmy.domain.enums.Status.SUCCESS );
        transaction.setReferenceNumber( java.util.UUID.randomUUID() );

        setToEntityFields( transaction, dto );

        return transaction;
    }

    @Override
    public TransactionRequest toTransactionRequest(Transaction entity) {
        if ( entity == null ) {
            return null;
        }

        TransactionRequest transactionRequest = new TransactionRequest();

        transactionRequest.setId( entity.getId() );
        transactionRequest.setAmount( entity.getAmount() );
        transactionRequest.setDescription( entity.getDescription() );
        transactionRequest.setCreatedAt( entity.getCreatedAt() );
        transactionRequest.setReferenceNumber( entity.getReferenceNumber() );
        transactionRequest.setStatus( entity.getStatus() );
        transactionRequest.setIdempotencyKey( entity.getIdempotencyKey() );

        return transactionRequest;
    }
}
