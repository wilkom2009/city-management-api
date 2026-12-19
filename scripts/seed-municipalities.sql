\if :{?seed_count}
\else
\echo 'seed_count is required and must be a non-negative integer'
DO $required$
BEGIN
	RAISE EXCEPTION 'seed_count is required';
END;
$required$;
\endif

\if :{?seed_namespace_last_ordinal}
\else
\set seed_namespace_last_ordinal 99999999
\endif

\echo seed namespace last ordinal: :seed_namespace_last_ordinal

BEGIN;

CREATE TEMPORARY TABLE seed_parameters (
	seed_count bigint NOT NULL
		CONSTRAINT seed_count_range CHECK (seed_count BETWEEN 0 AND 100000000),
	seed_namespace_last_ordinal bigint NOT NULL
		CONSTRAINT seed_namespace_last_ordinal_range
			CHECK (seed_namespace_last_ordinal BETWEEN 0 AND 99999999)
) ON COMMIT DROP;

INSERT INTO seed_parameters (seed_count, seed_namespace_last_ordinal)
VALUES (
	:'seed_count'::bigint,
	:'seed_namespace_last_ordinal'::bigint
);

CREATE FUNCTION pg_temp.seed_candidate_name(candidate_ordinal bigint)
RETURNS text
LANGUAGE plpgsql
IMMUTABLE
STRICT
AS $function$
DECLARE
	first_names text[] := ARRAY[
		'Aurora', 'Cedar', 'Copper', 'Harbor',
		'Juniper', 'Maple', 'Silver', 'Willow'
	];
	second_names text[] := ARRAY[
		'Haven', 'Valley', 'Grove', 'Crossing',
		'Heights', 'Springs', 'Reach', 'Terrace'
	];
BEGIN
	RETURN 'Fictional '
		|| first_names[(candidate_ordinal % 8) + 1]
		|| ' '
		|| second_names[((candidate_ordinal / 8) % 8) + 1];
END;
$function$;

DO $block$
DECLARE
	requested_count bigint;
	last_ordinal bigint;
	eligible_count bigint;
	candidate_ordinal bigint := 0;
	candidate_code text;
	inserted_count integer;
BEGIN
	SELECT seed_count, seed_namespace_last_ordinal
	INTO requested_count, last_ordinal
	FROM seed_parameters;

	IF requested_count = 0 THEN
		RETURN;
	END IF;

	SELECT count(*)
	INTO eligible_count
	FROM (
		SELECT
			id,
			code,
			name,
			substring(code FROM 3)::bigint AS ordinal
		FROM municipality
		WHERE code ~ '^CM[0-9]{8}$'
	) existing_candidate
	WHERE existing_candidate.ordinal <= last_ordinal
		AND existing_candidate.id =
			md5('city-management-api:municipality-seed:'
				|| existing_candidate.code)::uuid
		AND existing_candidate.name =
			pg_temp.seed_candidate_name(existing_candidate.ordinal);

	WHILE eligible_count < requested_count
			AND candidate_ordinal <= last_ordinal LOOP
		candidate_code := 'CM' || lpad(candidate_ordinal::text, 8, '0');
		INSERT INTO municipality (id, code, name)
		VALUES (
			md5('city-management-api:municipality-seed:' || candidate_code)::uuid,
			candidate_code,
			pg_temp.seed_candidate_name(candidate_ordinal)
		)
		ON CONFLICT DO NOTHING;
		GET DIAGNOSTICS inserted_count = ROW_COUNT;
		eligible_count := eligible_count + inserted_count;
		candidate_ordinal := candidate_ordinal + 1;
	END LOOP;

	IF eligible_count < requested_count THEN
		RAISE EXCEPTION
			'municipality seed namespace exhausted: found % eligible candidates, requested % through ordinal %',
			eligible_count,
			requested_count,
			last_ordinal;
	END IF;
END;
$block$;

COMMIT;
\echo municipality seed completed
