<A extends Appendable> A appendOptions(final A sb, final int width, final Options options, final int leftPad, final int descPad) throws IOException {
        final String lpad = createPadding(leftPad);
        final String dpad = createPadding(descPad);
        final int maxSince = showSince ? determineMaxSinceLength(options) + leftPad : 0;
        final List<StringBuilder> prefixList = new ArrayList<>();
        final List<Option> optList = options.helpOptions();
        if (getOptionComparator() != null) {
            Collections.sort(optList, getOptionComparator());
        }

        int max = 0;
        for (final Option option : optList) {
            final StringBuilder prefix = createOptionPrefix(option, lpad);
            prefixList.add(prefix);
            max = Math.max(prefix.length() + maxSince, max);
        }

        final int nextLineTabStop = max + descPad;
        if (showSince) {
            appendOptionsHeader(sb, width, nextLineTabStop, max, maxSince, leftPad, lpad);
        }

        int x = 0;
        for (final Iterator<Option> it = optList.iterator(); it.hasNext();) {
            final Option option = it.next();
            final StringBuilder optBuf = new StringBuilder(prefixList.get(x++).toString());
            appendOptionColumns(optBuf, option, max, maxSince, lpad);
            optBuf.append(dpad);
            appendOptionDescription(optBuf, option);
            appendWrappedText(sb, width, nextLineTabStop, optBuf.toString());
            if (it.hasNext()) {
                sb.append(getNewLine());
            }
        }
        return sb;
    }

    private StringBuilder createOptionPrefix(final Option option, final String lpad) {
        final StringBuilder prefix = new StringBuilder();
        if (option.getOpt() == null) {
            prefix.append(lpad).append("   ").append(getLongOptPrefix()).append(option.getLongOpt());
        } else {
            prefix.append(lpad).append(getOptPrefix()).append(option.getOpt());
            if (option.hasLongOpt()) {
                prefix.append(',').append(getLongOptPrefix()).append(option.getLongOpt());
            }
        }
        if (option.hasArg()) {
            appendOptionArgument(prefix, option);
        }
        return prefix;
    }

    private void appendOptionArgument(final StringBuilder prefix, final Option option) {
        final String argName = option.getArgName();
        if (argName != null && argName.isEmpty()) {
            prefix.append(' ');
        } else {
            prefix.append(option.hasLongOpt() ? longOptSeparator : " ");
            prefix.append("<").append(argName != null ? option.getArgName() : getArgName()).append(">");
        }
    }

    private void appendOptionsHeader(final Appendable sb, final int width, final int nextLineTabStop, final int max, final int maxSince,
            final int leftPad, final String lpad) throws IOException {
        final StringBuilder optHeader = new StringBuilder(HEADER_OPTIONS).append(createPadding(max - maxSince - HEADER_OPTIONS.length() + leftPad))
                .append(HEADER_SINCE);
        optHeader.append(createPadding(max - optHeader.length())).append(lpad).append(HEADER_DESCRIPTION);
        appendWrappedText(sb, width, nextLineTabStop, optHeader.toString());
        sb.append(getNewLine());
    }

    private void appendOptionColumns(final StringBuilder optBuf, final Option option, final int max, final int maxSince, final String lpad) {
        if (optBuf.length() < max) {
            optBuf.append(createPadding(max - maxSince - optBuf.length()));
            if (showSince) {
                optBuf.append(lpad).append(option.getSince() == null ? OptionFormatter.DEFAULT_OPT_PREFIX : option.getSince());
            }
            optBuf.append(createPadding(max - optBuf.length()));
        }
    }

    private void appendOptionDescription(final StringBuilder optBuf, final Option option) {
        if (deprecatedFormatFunction != null && option.isDeprecated()) {
            optBuf.append(deprecatedFormatFunction.apply(option).trim());
        } else if (option.getDescription() != null) {
            optBuf.append(option.getDescription());
        }
    }