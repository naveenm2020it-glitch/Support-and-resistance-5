"""HTTP GET with bounded retry, exponential backoff and Retry-After support."""
import logging
import time
from datetime import datetime, timezone
from email.utils import parsedate_to_datetime
from typing import Optional

import requests

logger = logging.getLogger(__name__)
RETRYABLE = {429, 500, 502, 503, 504}


def _retry_delay(retry_after: Optional[str], attempt: int, base_delay: float, max_delay: float) -> float:
    if retry_after:
        value = retry_after.strip()
        if value.isdigit():
            return min(float(value), max_delay)
        try:
            when = parsedate_to_datetime(value)
            if when.tzinfo is None:
                when = when.replace(tzinfo=timezone.utc)
            seconds = (when - datetime.now(timezone.utc)).total_seconds()
            return min(max(seconds, 0.0), max_delay)
        except (TypeError, ValueError, OverflowError):
            pass
    return min(base_delay * (2 ** (attempt - 1)), max_delay)


def fetch_with_retry(
    session: requests.Session,
    url: str,
    max_attempts: int = 5,
    base_delay: float = 2.0,
    max_delay: float = 60.0,
    timeout: int = 30,
) -> requests.Response:
    if max_attempts < 1:
        raise ValueError("max_attempts must be at least 1")

    last_exc: Optional[Exception] = None
    for attempt in range(1, max_attempts + 1):
        try:
            response = session.get(url, timeout=timeout, allow_redirects=True)
        except requests.exceptions.RequestException as exc:
            last_exc = exc
            if attempt < max_attempts:
                delay = _retry_delay(None, attempt, base_delay, max_delay)
                logger.warning(
                    "Request error %s (%s) — attempt %d/%d, sleep %.1fs",
                    url, exc, attempt, max_attempts, delay,
                )
                time.sleep(delay)
            continue

        if response.status_code in RETRYABLE:
            last_exc = requests.HTTPError(
                f"HTTP {response.status_code} for {url}", response=response
            )
            if attempt < max_attempts:
                delay = _retry_delay(
                    response.headers.get("Retry-After"), attempt, base_delay, max_delay
                )
                logger.warning(
                    "HTTP %s %s — attempt %d/%d, sleep %.1fs",
                    response.status_code, url, attempt, max_attempts, delay,
                )
                time.sleep(delay)
            continue

        # Non-retryable 4xx responses fail immediately; retrying a 404 cannot help.
        response.raise_for_status()
        return response

    raise RuntimeError(f"Failed {url} after {max_attempts} attempts") from last_exc
