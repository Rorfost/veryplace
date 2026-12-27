type LinkProps = React.ComponentProps<"a"> & {
    onNavigate?: (event: { preventDefault: () => void }) => void;
    prefetch?: boolean;
};

/** A link that never leaves the test: vi.mock("next/link", () => import("@/test/next-link")); */
export default function TestLink({
    onNavigate,
    prefetch,
    ...props
}: LinkProps) {
    return (
        <a
            {...props}
            data-prefetch={prefetch}
            onClick={(event) => {
                event.preventDefault();
                onNavigate?.(event);
            }}
        />
    );
}
