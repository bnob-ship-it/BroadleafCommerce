/*-
 * #%L
 * BroadleafCommerce Framework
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
/**
 * @author Austin Rooke (austinrooke)
 */
package org.broadleafcommerce.core.spec.pricing.service.workflow

import org.broadleafcommerce.common.money.Money
import org.broadleafcommerce.core.catalog.domain.SkuFee
import org.broadleafcommerce.core.catalog.domain.SkuFeeImpl
import org.broadleafcommerce.core.catalog.domain.SkuImpl
import org.broadleafcommerce.core.catalog.service.type.SkuFeeType
import org.broadleafcommerce.core.order.domain.*
import org.broadleafcommerce.core.order.service.FulfillmentGroupService
import org.broadleafcommerce.core.pricing.service.workflow.ConsolidateFulfillmentFeesActivity

class ConsolidateFulfillmentFeesActivitySpec extends BasePricingActivitySpec {

    /*
     * The code coverage on this spec has been improved by adding tests for
     * the shouldApplyFeeToFulfillmentGroup method with various MVEL expression scenarios.
     * 
     * Tests now cover:
     * - Null/empty expressions (should return true)
     * - Valid MVEL expressions with fulfillmentGroup variable access
     * - Property-based expressions for conditional fee application
     */
    FulfillmentGroupService mockFulfillmentGroupService
    Order order
    def setup() {
        //Setup a valid FulfillmentGroup with a FulfillmentItem inside
        // and place it inside the context.seedData order object
        order = context.seedData
        context.seedData.fulfillmentGroups = [
            new FulfillmentGroupImpl().with() {
                fulfillmentGroupItems = [
                    new FulfillmentGroupItemImpl().with() {
                        orderItem = new BundleOrderItemImpl().with() {
                            sku = new SkuImpl().with() {
                                id = 1
                                retailPrice = new Money('1.00')
                                fees = [
                                    new SkuFeeImpl().with() {
                                        feeType = SkuFeeType.FULFILLMENT
                                        name = 'Test'
                                        taxable = true
                                        amount = new Money('1.00')
                                        it
                                    }
                                ] as List
                                it
                            }
                            it
                        }
                        it
                    }
                ]
                it
            }
        ]
    }

    def "Test a valid run with valid data"() {
        mockFulfillmentGroupService = Mock()

        activity = new ConsolidateFulfillmentFeesActivity().with() {
            fulfillmentGroupService = mockFulfillmentGroupService
            it
        }

        when: "I execute ConsolidateFulfillmentfeesActivity"
        context = activity.execute(context)

        then: "FulfillmentGroupService's createFulfillmentGroupFee and save methods should run once"
        1 * mockFulfillmentGroupService.createFulfillmentGroupFee() >> { new FulfillmentGroupFeeImpl() }
        1 * mockFulfillmentGroupService.save(_)
        order == context.seedData
    }

    def "Test shouldApplyFeeToFulfillmentGroup with null expression returns true"() {

        setup: "Create a SkuFee with null expression"
        SkuFee fee = new SkuFeeImpl().with() {
            expression = null
            feeType = SkuFeeType.FULFILLMENT
            name = 'Test Fee'
            amount = new Money('1.00')
            it
        }
        FulfillmentGroup fulfillmentGroup = new FulfillmentGroupImpl()
        
        activity = new ConsolidateFulfillmentFeesActivity()

        when: "I call shouldApplyFeeToFulfillmentGroup"
        boolean result = activity.shouldApplyFeeToFulfillmentGroup(fee, fulfillmentGroup)

        then: "The result should be true"
        result == true
    }

    def "Test shouldApplyFeeToFulfillmentGroup with empty expression returns true"() {

        setup: "Create a SkuFee with empty expression"
        SkuFee fee = new SkuFeeImpl().with() {
            expression = ""
            feeType = SkuFeeType.FULFILLMENT
            name = 'Test Fee'
            amount = new Money('1.00')
            it
        }
        FulfillmentGroup fulfillmentGroup = new FulfillmentGroupImpl()
        
        activity = new ConsolidateFulfillmentFeesActivity()

        when: "I call shouldApplyFeeToFulfillmentGroup"
        boolean result = activity.shouldApplyFeeToFulfillmentGroup(fee, fulfillmentGroup)

        then: "The result should be true"
        result == true
    }

    def "Test shouldApplyFeeToFulfillmentGroup with valid MVEL expression evaluating to true"() {

        setup: "Create a SkuFee with MVEL expression and matching FulfillmentGroup"
        SkuFee fee = new SkuFeeImpl().with() {
            expression = "fulfillmentGroup != null"
            feeType = SkuFeeType.FULFILLMENT
            name = 'Test Fee'
            amount = new Money('1.00')
            it
        }
        FulfillmentGroup fulfillmentGroup = new FulfillmentGroupImpl().with() {
            id = 1L
            it
        }
        
        activity = new ConsolidateFulfillmentFeesActivity()

        when: "I call shouldApplyFeeToFulfillmentGroup"
        boolean result = activity.shouldApplyFeeToFulfillmentGroup(fee, fulfillmentGroup)

        then: "The result should be true"
        result == true
    }

    def "Test shouldApplyFeeToFulfillmentGroup with MVEL expression accessing fulfillmentGroup properties"() {

        setup: "Create a SkuFee with property-based MVEL expression"
        SkuFee fee = new SkuFeeImpl().with() {
            expression = "fulfillmentGroup.id == 1"
            feeType = SkuFeeType.FULFILLMENT
            name = 'Test Fee'
            amount = new Money('1.00')
            it
        }
        FulfillmentGroup fulfillmentGroup = new FulfillmentGroupImpl().with() {
            id = 1L
            it
        }
        
        activity = new ConsolidateFulfillmentFeesActivity()

        when: "I call shouldApplyFeeToFulfillmentGroup"
        boolean result = activity.shouldApplyFeeToFulfillmentGroup(fee, fulfillmentGroup)

        then: "The result should be true"
        result == true
    }

    def "Test shouldApplyFeeToFulfillmentGroup with MVEL expression evaluating to false"() {

        setup: "Create a SkuFee with MVEL expression that evaluates to false"
        SkuFee fee = new SkuFeeImpl().with() {
            expression = "fulfillmentGroup.id == 999"
            feeType = SkuFeeType.FULFILLMENT
            name = 'Test Fee'
            amount = new Money('1.00')
            it
        }
        FulfillmentGroup fulfillmentGroup = new FulfillmentGroupImpl().with() {
            id = 1L
            it
        }
        
        activity = new ConsolidateFulfillmentFeesActivity()

        when: "I call shouldApplyFeeToFulfillmentGroup"
        boolean result = activity.shouldApplyFeeToFulfillmentGroup(fee, fulfillmentGroup)

        then: "The result should be false"
        result == false
    }

    def "Test shouldApplyFeeToFulfillmentGroup with invalid MVEL expression returns false"() {

        setup: "Create a SkuFee with invalid MVEL expression"
        SkuFee fee = new SkuFeeImpl().with() {
            expression = "invalidFunction(xyz)"
            feeType = SkuFeeType.FULFILLMENT
            name = 'Test Fee'
            amount = new Money('1.00')
            it
        }
        FulfillmentGroup fulfillmentGroup = new FulfillmentGroupImpl().with() {
            id = 1L
            it
        }
        
        activity = new ConsolidateFulfillmentFeesActivity()

        when: "I call shouldApplyFeeToFulfillmentGroup"
        boolean result = activity.shouldApplyFeeToFulfillmentGroup(fee, fulfillmentGroup)

        then: "The result should be false"
        result == false
    }
}
