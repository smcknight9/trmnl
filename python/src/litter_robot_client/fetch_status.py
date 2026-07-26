import asyncio
import json
import os
from datetime import UTC, datetime, timedelta

import numpy as np
from pylitterbot import Account


def require_env(name: str) -> str:
    value = os.environ.get(name)

    if not value:
        raise RuntimeError(f"Missing required environment variable: {name}")

    return value


def median_or_none(values: list[float]) -> float | None:
    if not values:
        return None

    return round(float(np.median(values)), 2)


def average_or_none(values: list[float]) -> float | None:
    if not values:
        return None

    return round(float(np.average(values)), 2)


async def fetch_status() -> dict[str, object]:
    account = Account()

    try:
        await account.connect(
            username=require_env("LITTER_ROBOT_ACCOUNT"),
            password=require_env("LITTER_ROBOT_PASSWORD"),
            load_robots=True,
            load_pets=True,
        )

        if not account.robots:
            raise RuntimeError("No Litter Robots were returned for this account")

        if not account.pets:
            raise RuntimeError("No pets were returned for this account")

        robot = account.robots[0]
        bonnie = account.pets[0]

        weight_history = await bonnie.fetch_weight_history(limit=500)

        now = datetime.now(UTC)
        daily_cutoff = now - timedelta(hours=24)
        weekly_cutoff = now - timedelta(weeks=1)

        daily_weights = [
            reading.weight
            for reading in weight_history
            if reading.timestamp >= daily_cutoff
        ]

        weekly_weights = [
            reading.weight
            for reading in weight_history
            if reading.timestamp >= weekly_cutoff
        ]

        return {
            "observedAt": now.isoformat(),
            "robot": {
                "name": robot.name,
                "drawerLevelPercent": robot.waste_drawer_level,
            },
            "pet": {
                "name": bonnie.name,
                "weight24HourMedianLb": median_or_none(daily_weights),
                "weight7DayAverageLb": average_or_none(weekly_weights),
                "readings24Hours": len(daily_weights),
                "readings7Days": len(weekly_weights)
            },
        }

    finally:
        await account.disconnect()


def main() -> None:
    status = asyncio.run(fetch_status())


if __name__ == "__main__":
    main()