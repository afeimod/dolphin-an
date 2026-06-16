// Copyright 2026 Dolphin Emulator Project
// SPDX-License-Identifier: GPL-2.0-or-later

#pragma once

#include <memory>
#include <vector>

#include "CameraCommon/CameraInterface/CameraInterface.h"

class CameraBackend
{
public:
  virtual ~CameraBackend() = default;

  virtual std::vector<std::unique_ptr<CameraInterface>> Enumerate() = 0;
};
