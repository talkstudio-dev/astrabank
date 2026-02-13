package com.bankenterprise.transfer.rest;

import com.bankenterprise.transfer.dto.TransferRequest;
import com.bankenterprise.transfer.dto.TransferResponse;
import com.bankenterprise.transfer.exception.AccountNotFoundException;
import com.bankenterprise.transfer.exception.InsufficientFundsException;
import com.bankenterprise.transfer.exception.TransferException;
import com.bankenterprise.transfer.service.FundTransferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JAX-RS REST Resource for Fund Transfer operations
 */
@Component
@Path("/api/v1/transfers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransferResource {
    
    private static final Logger logger = LoggerFactory.getLogger(TransferResource.class);
    
    @Autowired
    private FundTransferService transferService;
    
//    TransferResource(FundTransferService transferService) {
//		this.transferService = transferService;
//		// Default constructor for JAX-RS
//	}
//    
    
    /**
     * Initiate a new fund transfer
     * POST /api/v1/transfers
     */
    @POST
    public Response initiateTransfer(TransferRequest request) {
        if (request == null) {
            logger.warn("REST: Transfer request payload is missing");
            return buildErrorResponse(Response.Status.BAD_REQUEST, "Transfer request is required");
        }

        logger.info("REST: Initiating transfer from {} to {}", 
            request.getFromAccountNumber(), 
            request.getToAccountNumber());
        
        try {
            TransferResponse response = transferService.initiateTransfer(request);
            
            logger.info("REST: Transfer initiated successfully: {}", 
                response.getReferenceNumber());
            
            return Response.status(Response.Status.CREATED)
                .entity(response)
                .build();
                
        } catch (AccountNotFoundException e) {
            logger.error("REST: Account not found", e);
            return buildErrorResponse(Response.Status.NOT_FOUND, e.getMessage());
            
        } catch (InsufficientFundsException e) {
            logger.error("REST: Insufficient funds", e);
            return buildErrorResponse(Response.Status.BAD_REQUEST, e.getMessage());
            
        } catch (TransferException e) {
            logger.error("REST: Transfer failed", e);
            return buildErrorResponse(Response.Status.BAD_REQUEST, e.getMessage());
            
        } catch (Exception e) {
            logger.error("REST: Internal server error", e);
            return buildErrorResponse(Response.Status.INTERNAL_SERVER_ERROR, 
                "An unexpected error occurred");
        }
    }
    
    /**
     * Get transfer by reference number
     * GET /api/v1/transfers/{referenceNumber}
     */
    @GET
    @Path("/{referenceNumber}")
    public Response getTransfer(@PathParam("referenceNumber") String referenceNumber) {
        logger.info("REST: Fetching transfer: {}", referenceNumber);
        
        try {
            TransferResponse response = transferService.getTransferByReference(referenceNumber);
            
            return Response.ok(response).build();
            
        } catch (TransferException e) {
            logger.error("REST: Transfer not found: {}", referenceNumber, e);
            return buildErrorResponse(Response.Status.NOT_FOUND, e.getMessage());
            
        } catch (Exception e) {
            logger.error("REST: Error fetching transfer", e);
            return buildErrorResponse(Response.Status.INTERNAL_SERVER_ERROR, 
                "An unexpected error occurred");
        }
    }
    
    /**
     * Get transfer history for an account
     * GET /api/v1/transfers/history/{accountNumber}?limit=10
     */
    @GET
    @Path("/history/{accountNumber}")
    public Response getTransferHistory(
            @PathParam("accountNumber") String accountNumber,
            @QueryParam("limit") @DefaultValue("10") int limit) {
        
        logger.info("REST: Fetching transfer history for account: {}", accountNumber);
        
        try {
            List<TransferResponse> transfers = transferService.getTransferHistory(accountNumber, limit);
            
            Map<String, Object> response = new HashMap<>();
            response.put("accountNumber", accountNumber);
            response.put("count", transfers.size());
            response.put("transfers", transfers);
            
            return Response.ok(response).build();
            
        } catch (Exception e) {
            logger.error("REST: Error fetching transfer history", e);
            return buildErrorResponse(Response.Status.INTERNAL_SERVER_ERROR, 
                "An unexpected error occurred");
        }
    }
    
    /**
     * Get pending transfers
     * GET /api/v1/transfers/pending
     */
    @GET
    @Path("/pending")
    public Response getPendingTransfers() {
        logger.info("REST: Fetching pending transfers");
        
        try {
            List<TransferResponse> transfers = transferService.getPendingTransfers();
            
            Map<String, Object> response = new HashMap<>();
            response.put("count", transfers.size());
            response.put("transfers", transfers);
            
            return Response.ok(response).build();
            
        } catch (Exception e) {
            logger.error("REST: Error fetching pending transfers", e);
            return buildErrorResponse(Response.Status.INTERNAL_SERVER_ERROR, 
                "An unexpected error occurred");
        }
    }
    
    /**
     * Health check endpoint
     * GET /api/v1/transfers/health
     */
    @GET
    @Path("/health")
    public Response healthCheck() {
        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "Fund Transfer Service");
        health.put("timestamp", new java.util.Date().toString());
        
        return Response.ok(health).build();
    }
    
    /**
     * Build error response
     */
    private Response buildErrorResponse(Response.Status status, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("status", status.getStatusCode());
        error.put("error", status.getReasonPhrase());
        error.put("message", message);
        error.put("timestamp", new java.util.Date());
        
        return Response.status(status).entity(error).build();
    }
}
