INSERT INTO accounts (
    financial_profile_id,
    alias,
    account_type,
    last_four_digits,
    credit_limit,
    is_active,
    created_at,
    updated_at
)
SELECT
    profile.id,
    'efectivo',
    'EFECTIVO',
    NULL,
    NULL,
    TRUE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM financial_profiles profile
WHERE NOT EXISTS (
    SELECT 1
    FROM accounts account
    WHERE account.financial_profile_id = profile.id
      AND LOWER(TRIM(account.alias)) = 'efectivo'
);
