function order --description 'Open a command template for editing'
    if test (count $argv) -eq 0
        echo "Usage: order <name>" >&2
        return 1
    end

    # Local orders take precedence over deployed ones
    set -l f
    for dir in ~/.config/orders ~/.config/fish/orders
        if test -f $dir/$argv[1].fish
            set f $dir/$argv[1].fish
            break
        end
    end

    if not set -q f[1]
        echo "order: no such order: $argv[1]" >&2
        return 1
    end

    commandline -r -- (string join \n (cat $f))
    edit_command_buffer
end
