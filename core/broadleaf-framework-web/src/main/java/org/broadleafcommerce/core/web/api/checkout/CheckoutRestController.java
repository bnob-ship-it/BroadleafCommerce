/*-
 * #%L
 * BroadleafCommerce Framework Web
 * %%
 * Copyright (C) 2009 - 2025 Broadleaf Commerce
 * %%
 * Licensed under the Broadleaf Fair Use License Agreement, Version 1.0
 * (the "Fair Use License" located  at http://license.broadleafcommerce.org/fair_use_license-1.0.txt)
 * unless the restrictions on use therein are violated and require payment to Broadleaf in which case
 * the Broadleaf End User License Agreement (EULA), Version 1.1
 * (the "Commercial License" located at http://license.broadleafcommerce.org/commercial_license-1.1.txt)
 * shall apply.
 * 
 * Alternatively, the Commercial License may be replaced with a mutually agreed upon license (the "Custom License")
 * between you and Broadleaf Commerce. You may not use this file except in compliance with the applicable license.
 * #L%
 */
package org.broadleafcommerce.core.web.api.checkout;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.broadleafcommerce.common.exception.ServiceException;
import org.broadleafcommerce.common.payment.PaymentGatewayType;
import org.broadleafcommerce.common.payment.PaymentTransactionType;
import org.broadleafcommerce.common.payment.PaymentType;
import org.broadleafcommerce.common.vendor.service.exception.PaymentException;
import org.broadleafcommerce.common.web.controller.annotation.FrameworkRestController;
import org.broadleafcommerce.core.checkout.service.gateway.PassthroughPaymentConstants;
import org.broadleafcommerce.core.order.domain.NullOrderImpl;
import org.broadleafcommerce.core.order.domain.Order;
import org.broadleafcommerce.core.payment.domain.OrderPayment;
import org.broadleafcommerce.core.payment.domain.PaymentTransaction;
import org.broadleafcommerce.core.pricing.service.exception.PricingException;
import org.broadleafcommerce.core.web.checkout.model.OrderInfoForm;
import org.broadleafcommerce.core.web.controller.checkout.AbstractCheckoutController;
import org.broadleafcommerce.core.web.order.CartState;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@FrameworkRestController
@RequestMapping("/api/v1/checkout")
@Tag(name = "Checkout", description = "Checkout operations for order processing")
public class CheckoutRestController extends AbstractCheckoutController {

    private static final Log LOG = LogFactory.getLog(CheckoutRestController.class);

    @Operation(
        summary = "Save order details",
        description = "Saves global order details such as customer email address for checkout"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Order details saved successfully",
            content = @Content(schema = @Schema(implementation = OrderResponse.class))
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Invalid request data",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Cart not found",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "500", 
            description = "Internal server error",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        )
    })
    @PostMapping("/order-details")
    public ResponseEntity<?> saveOrderDetails(
            HttpServletRequest request,
            @Parameter(description = "Order information form", required = true)
            @Valid @RequestBody OrderInfoForm orderInfoForm,
            BindingResult result
    ) {
        try {
            Order cart = CartState.getCart();
            
            if (cart == null || cart instanceof NullOrderImpl) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new CheckoutResponse(false, "Cart not found"));
            }

            orderInfoFormValidator.validate(orderInfoForm, result);
            if (result.hasErrors()) {
                try {
                    cart.setEmailAddress(null);
                    orderService.save(cart, false);
                } catch (PricingException pe) {
                    LOG.error("Error when clearing email address from cart", pe);
                }
                
                return ResponseEntity.badRequest()
                    .body(new CheckoutResponse(false, "Validation errors: " + result.getAllErrors()));
            }

            try {
                cart.setEmailAddress(orderInfoForm.getEmailAddress());
                cart = orderService.save(cart, false);
                
                OrderResponse response = new OrderResponse(
                    cart.getId(),
                    cart.getOrderNumber(),
                    cart.getTotal() != null ? cart.getTotal().getAmount() : null,
                    cart.getStatus() != null ? cart.getStatus().getType() : null,
                    cart.getEmailAddress()
                );
                
                return ResponseEntity.ok(response);
            } catch (PricingException pe) {
                LOG.error("Error when saving email address to cart", pe);
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new CheckoutResponse(false, "Error saving order details"));
            }
        } catch (Exception e) {
            LOG.error("Unexpected error in saveOrderDetails", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new CheckoutResponse(false, "Internal server error"));
        }
    }

    @Operation(
        summary = "Process checkout",
        description = "Finalizes the checkout process for the current cart, applying payments and creating an order"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Checkout successful",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Invalid request or checkout failed",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Cart not found",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "500", 
            description = "Internal server error",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        )
    })
    @PostMapping("/process")
    public ResponseEntity<CheckoutResponse> processCheckout() {
        try {
            Order cart = CartState.getCart();
            
            if (cart == null || cart instanceof NullOrderImpl) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new CheckoutResponse(false, "Cart not found"));
            }

            try {
                String orderNumber = initiateCheckout(cart.getId());
                if (orderNumber != null) {
                    String confirmationUrl = "/confirmation/" + orderNumber;
                    return ResponseEntity.ok(new CheckoutResponse(true, orderNumber, confirmationUrl));
                } else {
                    return ResponseEntity.badRequest()
                        .body(new CheckoutResponse(false, "Checkout processing failed"));
                }
            } catch (Exception e) {
                LOG.error("Error processing checkout", e);
                return ResponseEntity.badRequest()
                    .body(new CheckoutResponse(false, "Checkout failed: " + e.getMessage()));
            }
        } catch (Exception e) {
            LOG.error("Unexpected error in processCheckout", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new CheckoutResponse(false, "Internal server error"));
        }
    }

    @Operation(
        summary = "Process passthrough checkout",
        description = "Creates a passthrough payment and completes checkout for payment types like COD"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Passthrough checkout successful",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Invalid payment type or checkout failed",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Cart not found",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        ),
        @ApiResponse(
            responseCode = "500", 
            description = "Internal server error",
            content = @Content(schema = @Schema(implementation = CheckoutResponse.class))
        )
    })
    @PostMapping("/passthrough")
    public ResponseEntity<CheckoutResponse> processPassthroughCheckout(
            @Parameter(description = "Payment type for passthrough checkout", required = true, example = "COD")
            @RequestParam String paymentType
    ) {
        try {
            Order cart = CartState.getCart();
            
            if (cart == null || cart instanceof NullOrderImpl) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new CheckoutResponse(false, "Cart not found"));
            }

            try {
                PaymentType type = PaymentType.getInstance(paymentType);
                if (type == null) {
                    return ResponseEntity.badRequest()
                        .body(new CheckoutResponse(false, "Invalid payment type: " + paymentType));
                }

                String orderNumber = processPassthroughCheckoutInternal(type);
                if (orderNumber != null) {
                    String confirmationUrl = "/confirmation/" + orderNumber;
                    return ResponseEntity.ok(new CheckoutResponse(true, orderNumber, confirmationUrl));
                } else {
                    return ResponseEntity.badRequest()
                        .body(new CheckoutResponse(false, "Passthrough checkout failed"));
                }
            } catch (PaymentException | PricingException e) {
                LOG.error("Error processing passthrough checkout", e);
                return ResponseEntity.badRequest()
                    .body(new CheckoutResponse(false, "Checkout failed: " + e.getMessage()));
            }
        } catch (Exception e) {
            LOG.error("Unexpected error in processPassthroughCheckout", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new CheckoutResponse(false, "Internal server error"));
        }
    }

    private String processPassthroughCheckoutInternal(PaymentType paymentType) throws PaymentException, PricingException, Exception {
        Order cart = CartState.getCart();

        OrderPayment passthroughPayment = orderPaymentService.create();
        passthroughPayment.setType(paymentType);
        passthroughPayment.setPaymentGatewayType(PaymentGatewayType.PASSTHROUGH);
        passthroughPayment.setAmount(cart.getTotalAfterAppliedPayments());
        passthroughPayment.setOrder(cart);

        // Create the transaction for the payment
        PaymentTransaction transaction = orderPaymentService.createTransaction();
        transaction.setAmount(cart.getTotalAfterAppliedPayments());
        transaction.setRawResponse("Passthrough Payment");
        transaction.setSuccess(true);
        transaction.setType(PaymentTransactionType.AUTHORIZE_AND_CAPTURE);
        transaction.getAdditionalFields().put(
                PassthroughPaymentConstants.PASSTHROUGH_PAYMENT_TYPE,
                paymentType.getType()
        );

        transaction.setOrderPayment(passthroughPayment);
        passthroughPayment.addTransaction(transaction);
        orderService.addPaymentToOrder(cart, passthroughPayment, null);

        orderService.save(cart, true);

        return initiateCheckout(cart.getId());
    }

    public String initiateCheckout(Long orderId) throws Exception {
        if (paymentGatewayCheckoutService != null && orderId != null) {
            return paymentGatewayCheckoutService.initiateCheckout(orderId);
        }
        return null;
    }
}
