function pmount --description 'Generate podman -v mirror-mount flags'
    argparse 'z' -- $argv
    or return 1

    set -l opts
    set -q _flag_z && set opts z

    for path in $argv
        set -l real (realpath $path)
        if set -q opts[1]
            printf '-v %s:%s:%s ' $real $real (string join ',' $opts)
        else
            printf '-v %s:%s ' $real $real
        end
    end
end
