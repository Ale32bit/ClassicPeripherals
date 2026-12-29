local completion = require "cc.completion"
local args = { ... }

local readyEnum = {
    client_side = "This shouldn't happen",
    launching = "Already launching",
    empty = "Satellite not found",
    no_firmware = "Satellite requires firmware to flash first. Use program 'flash'",
    no_fuel = "Not enough gunpowder or firework rocket missing",
    obstructed = "Sky not clear",
    occupied = "A satellite is already launched here",
    crowded = "Too many satellites nearby",
    ready = "Ready"
}

local launcher = peripheral.find("satellite_launcher")

local function help()
    local programName = arg[0] or fs.getName(shell.getRunningProgram())
    print("Usage: ")
    print(programName, "launch")
    print(programName, "channel", "[channel]")
    print(programName, "[uuid]", "status")
    print(programName, "[uuid]", "restart")
    print(programName, "[uuid]", "update", "<firmware path>")
    print(programName, "[uuid]", "destroy")
end

if #args == 0 then
    help()
    return
end

if not launcher then
    printError("Satellite launcher not found!")
    return
end

local function launch()
    local ok, reason = launcher.isReady()
    if not ok then
        local text = readyEnum[reason] or reason
        printError("Unable to launch satellite: " .. text)
        return
    end

    local type = launcher.getType()
    local channel = launcher.getChannel()

    -- Just for effect, it could have been instant but boring
    print("Starting launch sequence...")
    print("Satellite is of type '" .. type .. "'...")
    print("Channel is", channel)

    for i = 3, 1, -1 do
        print("Launching in " .. i .. "...")
        sleep(1)
    end

    local uuid = launcher.launch()

    print("Satellite launched with UUID:")
    print(" -", uuid:sub(1, 8) .. "...")
    print("Saving to setting 'satellite.uuid'...")
    settings.set("satellite.uuid", uuid)
    settings.save()
end

local function channel(par)
    if not par or #par == 0 then
        print("Configured channel:", launcher.getChannel())
        return
    end

    local ch = tonumber(par)
    if not ch or ch < 0 or ch > 0xFFFF then
        printError("Channel must be a number between 0 and 65535")
        return
    end

    launcher.setChannel(ch)
    print("Launcher configured to channel", ch)
end

local function satellite(uuid, verb, par)
    if not uuid:find("-") then
        par = verb
        verb = uuid
        uuid = settings.get("satellite.uuid")
        if not uuid then
            printError("No satellite saved in computer")
            return
        end
    end

    if verb == "status" then
        local ok, trapCause, trapValue = launcher.getStatus(uuid)
        print("Satellite status:", ok, trapCause or "", trapValue or "")
    elseif verb == "restart" then
        print("Restarting satellite...")
        launcher.restart(uuid)
    elseif verb == "update" then
        if not par then
            help()
            return
        end

        local firmwarePath = shell.resolve(par)
        if not fs.exists(firmwarePath) then
            printError("File not found")
        end
        local f = fs.open(firmwarePath, "rb")
        local firmware = f.readAll()
        f.close()

        launcher.update(uuid, firmware)

        print("Satellite firmware uploaded. Restart to apply.")
    elseif verb == "destroy" then
        -- stolen from cc.internal.import
        while true do
            write("Are you sure? (yes/no) ")

            local input = read(nil, nil, function (t)
                return completion.choice(t, { "yes", "no" })
            end)
            if not input then return end

            input = input:lower()
            if input == "" or input == "yes" or input == "y" then
                break
            elseif input == "no" or input == "n" then
                return
            end
        end

        launcher.destroy(uuid)
        print("Satellite destruction submitted")
    else
        help()
    end
end

if args[1] == "launch" then
    launch()
elseif args[1] == "channel" then
    channel(args[2])
else
    satellite(args[1], args[2], args[3])
end
