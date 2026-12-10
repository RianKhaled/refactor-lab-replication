<A extends Appendable> A appendOptions(final A sb, final int width, final Options options, final int leftPad, final int descPad) throws IOException {
        final String lpad = createPadding(leftPad);
        final String dpad = createPadding(descPad);
        int max = 0;
        final int maxSince = showSince ? determineMaxSinceLength(options) + leftPad : 0;
        final List<StringBuilder> prefixList = new ArrayList<>();
        final List<Option> optList = options.helpOptions();
        if (getOptionComparator() != null) {
            Collections.sort(optList, getOptionComparator());
        }
        for (final Option option : optList) {
            final StringBuilder optBuf = buildOptionPrefix(lpad, option);
            prefixList.add(optBuf);
            max = Math.max(optBuf.length() + maxSince, max);
        }
        final int nextLineTabStop = max + descPad;
        if (showSince) {
            appendWrappedText(sb, width, nextLineTabStop, buildOptionsHeader(lpad, leftPad, max, maxSince));
            sb.append(getNewLine());
        }
        int x = 0;
        for (final Iterator<Option> it = optList.iterator(); it.hasNext();) {
            final Option option = it.next();
            final String optLine = buildOptionLine(option, prefixList.get(x++).toString(), lpad, dpad, max, maxSince);
            appendWrappedText(sb, width, nextLineTabStop, optLine);
            if (it.hasNext()) {
                sb.append(getNewLine());
            }
        }
        return sb;
    }

    private StringBuilder buildOptionPrefix(final String lpad, final Option option) {
        final StringBuilder optBuf = new StringBuilder();
        if (option.getOpt() == null) {
            optBuf.append(lpad).append("   ").append(getLongOptPrefix()).append(option.getLongOpt());
        } else {
            optBuf.append(lpad).append(getOptPrefix()).append(option.getOpt());
            if (option.hasLongOpt()) {
                optBuf.append(',').append(getLongOptPrefix()).append(option.getLongOpt());
            }
        }
        if (option.hasArg()) {
            appendOptionArgument(optBuf, option);
        }
        return optBuf;
    }

    private void appendOptionArgument(final StringBuilder optBuf, final Option option) {
        final String argName = option.getArgName();
        if (argName != null && argName.isEmpty()) {
            optBuf.append(' ');
        } else {
            optBuf.append(option.hasLongOpt() ? longOptSeparator : " ");
            optBuf.append("<").append(argName != null ? option.getArgName() : getArgName()).append(">");
        }
    }

    private String buildOptionsHeader(final String lpad, final int leftPad, final int max, final int maxSince) {
        final StringBuilder optHeader = new StringBuilder(HEADER_OPTIONS).append(createPadding(max - maxSince - HEADER_OPTIONS.length() + leftPad))
                .append(HEADER_SINCE);
        optHeader.append(createPadding(max - optHeader.length())).append(lpad).append(HEADER_DESCRIPTION);
        return optHeader.toString();
    }

    private String buildOptionLine(final Option option, final String prefix, final String lpad, final String dpad, final int max, final int maxSince) {
        final StringBuilder optBuf = new StringBuilder(prefix);
        if (optBuf.length() < max) {
            optBuf.append(createPadding(max - maxSince - optBuf.length()));
            if (showSince) {
                optBuf.append(lpad).append(option.getSince() == null ? OptionFormatter.DEFAULT_OPT_PREFIX : option.getSince());
            }
            optBuf.append(createPadding(max - optBuf.length()));
        }
        optBuf.append(dpad);
        appendOptionDescription(optBuf, option);
        return optBuf.toString();
    }

    private void appendOptionDescription(final StringBuilder optBuf, final Option option) {
        if (deprecatedFormatFunction != null && option.isDeprecated()) {
            optBuf.append(deprecatedFormatFunction.apply(option).trim());
        } else if (option.getDescription() != null) {
            optBuf.append(option.getDescription());
        }
    }