-- Reference data so the API is usable immediately after startup. Everything here is a normal
-- row; tweaking prices, benefit grants, or tier-rule thresholds afterwards is a data change,
-- not a code change.

INSERT INTO membership_plans (plan_type, name, price, currency, is_active) VALUES
    ('MONTHLY',   'Monthly Membership',   199.00,  'INR', TRUE),
    ('QUARTERLY', 'Quarterly Membership', 499.00,  'INR', TRUE),
    ('YEARLY',    'Yearly Membership',    1499.00, 'INR', TRUE);

INSERT INTO membership_tiers (code, name, tier_rank, is_active) VALUES
    ('SILVER',   'Silver',   1, TRUE),
    ('GOLD',     'Gold',     2, TRUE),
    ('PLATINUM', 'Platinum', 3, TRUE);

INSERT INTO benefits (type, name, description) VALUES
    ('FREE_DELIVERY',        'Free Delivery',          'Free delivery on eligible orders'),
    ('DISCOUNT_PERCENTAGE',  'Extra Discount',          'Extra percentage discount on selected items/categories'),
    ('EARLY_ACCESS',         'Early Access to Sales',   'Early access to sales and exclusive deals'),
    ('PRIORITY_SUPPORT',     'Priority Support',        'Priority customer support'),
    ('EXCLUSIVE_COUPON',     'Exclusive Coupon',        'Tier-exclusive coupon code');

-- Silver: entry tier, a modest discount and nothing else.
INSERT INTO tier_benefits (tier_id, benefit_id, config_value)
SELECT t.id, b.id, v.config_value
FROM (VALUES
    ('SILVER', 'DISCOUNT_PERCENTAGE', '5')
) AS v(tier_code, benefit_type, config_value)
JOIN membership_tiers t ON t.code = v.tier_code
JOIN benefits b ON b.type = v.benefit_type;

-- Gold: free delivery, better discount, early access.
INSERT INTO tier_benefits (tier_id, benefit_id, config_value)
SELECT t.id, b.id, v.config_value
FROM (VALUES
    ('GOLD', 'FREE_DELIVERY',       'true'),
    ('GOLD', 'DISCOUNT_PERCENTAGE', '10'),
    ('GOLD', 'EARLY_ACCESS',        'true')
) AS v(tier_code, benefit_type, config_value)
JOIN membership_tiers t ON t.code = v.tier_code
JOIN benefits b ON b.type = v.benefit_type;

-- Platinum: everything, at the best rate, plus priority support and an exclusive coupon.
INSERT INTO tier_benefits (tier_id, benefit_id, config_value)
SELECT t.id, b.id, v.config_value
FROM (VALUES
    ('PLATINUM', 'FREE_DELIVERY',       'true'),
    ('PLATINUM', 'DISCOUNT_PERCENTAGE', '20'),
    ('PLATINUM', 'EARLY_ACCESS',        'true'),
    ('PLATINUM', 'PRIORITY_SUPPORT',    '24x7'),
    ('PLATINUM', 'EXCLUSIVE_COUPON',    'PLATINUM-EXTRA10')
) AS v(tier_code, benefit_type, config_value)
JOIN membership_tiers t ON t.code = v.tier_code
JOIN benefits b ON b.type = v.benefit_type;

-- Tier-eligibility rules: satisfying ANY one rule on a tier qualifies a user for it.
-- Gold: 5+ orders this month, OR INR 5,000+ spent this month, OR belongs to the GOLD_INVITE cohort.
INSERT INTO tier_rules (tier_id, rule_type, threshold_value, cohort_value)
SELECT t.id, v.rule_type, v.threshold_value, v.cohort_value
FROM (VALUES
    ('GOLD', 'MIN_ORDER_COUNT', 5::numeric,     NULL),
    ('GOLD', 'MIN_ORDER_VALUE', 5000::numeric,  NULL),
    ('GOLD', 'COHORT_MATCH',    NULL::numeric,  'GOLD_INVITE')
) AS v(tier_code, rule_type, threshold_value, cohort_value)
JOIN membership_tiers t ON t.code = v.tier_code;

-- Platinum: 15+ orders this month, OR INR 20,000+ spent this month, OR belongs to the VIP cohort.
INSERT INTO tier_rules (tier_id, rule_type, threshold_value, cohort_value)
SELECT t.id, v.rule_type, v.threshold_value, v.cohort_value
FROM (VALUES
    ('PLATINUM', 'MIN_ORDER_COUNT', 15::numeric,    NULL),
    ('PLATINUM', 'MIN_ORDER_VALUE', 20000::numeric, NULL),
    ('PLATINUM', 'COHORT_MATCH',    NULL::numeric,   'VIP')
) AS v(tier_code, rule_type, threshold_value, cohort_value)
JOIN membership_tiers t ON t.code = v.tier_code;
