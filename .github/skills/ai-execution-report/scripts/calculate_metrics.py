import argparse
import json


def calculate_metrics(input_tokens, cached_tokens, output_tokens):
    if min(input_tokens, cached_tokens, output_tokens) < 0:
        raise ValueError("Token counts cannot be negative.")

    if cached_tokens > input_tokens:
        raise ValueError("Cached tokens cannot exceed input tokens.")

    return {
        "input_tokens": input_tokens,
        "cached_tokens": cached_tokens,
        "uncached_tokens": input_tokens - cached_tokens,
        "output_tokens": output_tokens,
        "total_tokens": input_tokens + output_tokens,
        "cache_hit_ratio_percent": (
            round(cached_tokens / input_tokens * 100, 2)
            if input_tokens else None
        )
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", type=int, required=True)
    parser.add_argument("--cached", type=int, required=True)
    parser.add_argument("--output", type=int, required=True)
    args = parser.parse_args()

    try:
        metrics = calculate_metrics(args.input, args.cached, args.output)
        print(json.dumps(metrics, indent=2))
    except ValueError as error:
        parser.error(str(error))