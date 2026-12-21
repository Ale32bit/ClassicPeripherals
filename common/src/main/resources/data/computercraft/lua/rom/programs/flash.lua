local args = {...}

local launcher = peripheral.find("satellite_launcher")

if #args == 0 then
    local programName = arg[0] or fs.getName(shell.getRunningProgram())
    print("Usage: " .. programName .. " <firmware> [label]")
    return
end

if not launcher then
    printError("Satellite launcher not found!")
    return
end

local firmwareName = shell.resolve(args[1])
local label = args[2]

launcher.flash(firmwareName, label)

print("Firmware flashed to device.")